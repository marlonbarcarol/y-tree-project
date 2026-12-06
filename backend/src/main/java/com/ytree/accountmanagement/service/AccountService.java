package com.ytree.accountmanagement.service;

import com.ytree.accountmanagement.domain.Account;
import com.ytree.accountmanagement.domain.AccountRepository;
import com.ytree.accountmanagement.domain.AccountsOverview;
import com.ytree.accountmanagement.domain.Client;
import com.ytree.accountmanagement.domain.ClientRepository;
import com.ytree.accountmanagement.domain.Provider;
import com.ytree.accountmanagement.domain.ProviderId;
import com.ytree.accountmanagement.domain.ProviderRepository;
import com.ytree.accountmanagement.domain.Statement;
import com.ytree.accountmanagement.domain.exception.AccountNotFoundException;
import com.ytree.accountmanagement.domain.exception.AlreadySubmittedException;
import com.ytree.accountmanagement.domain.exception.NotReadyToSubmitException;
import com.ytree.accountmanagement.domain.exception.ProviderAlreadyHeldException;
import com.ytree.accountmanagement.domain.exception.StatementDatedInFutureException;
import com.ytree.accountmanagement.domain.exception.UnknownProviderException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The use cases of the screen. Each one is a transaction, and answers with the accounts as they
 * stand afterwards.
 *
 * <p>A change first locks the client's row, so a second change waits until the first commits or
 * rolls back, then sees its result. A refused change throws, so it rolls back and leaves nothing
 * behind.
 */
@Service
public class AccountService {

  private static final Logger LOG = LoggerFactory.getLogger(AccountService.class);

  private final ClientRepository clientRepository;
  private final AccountRepository accountRepository;
  private final ProviderRepository providerRepository;
  private final Clock clock;

  public AccountService(
      ClientRepository clientRepository,
      AccountRepository accountRepository,
      ProviderRepository providerRepository,
      Clock clock) {
    this.clientRepository = clientRepository;
    this.accountRepository = accountRepository;
    this.providerRepository = providerRepository;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public AccountsOverview overview() {
    return overviewOf(client());
  }

  /**
   * The whole catalogue, held or not. The picker hides the ones the client holds, and {@link
   * #addAccounts} refuses them.
   */
  @Transactional(readOnly = true)
  public List<Provider> providers() {
    return providerRepository.findAllOrderedByName();
  }

  /**
   * All or nothing: if any provider is refused, nothing is added. A provider picked twice is added
   * once.
   *
   * @throws UnknownProviderException a provider id is not in the catalogue
   * @throws AlreadySubmittedException the client has submitted
   * @throws ProviderAlreadyHeldException the client already has an account with one of them
   */
  @Transactional
  public AccountsOverview addAccounts(List<ProviderId> providerIds) {
    var providers = providers(providerIds);
    var client = clientForUpdate();
    client.requireNotSubmitted();

    var alreadyHeld = accountRepository.providersHeldAmong(providers);
    if (!alreadyHeld.isEmpty()) {
      throw new ProviderAlreadyHeldException(alreadyHeld);
    }
    providers.forEach(provider -> accountRepository.save(Account.open(client, provider)));
    return overviewOf(client);
  }

  /**
   * @throws AlreadySubmittedException the client has submitted
   * @throws AccountNotFoundException the client has no such account
   */
  @Transactional
  public AccountsOverview removeAccount(UUID accountId) {
    // Lock first: an account read before the lock could be removed by another change meanwhile.
    var client = clientForUpdate();
    client.requireNotSubmitted();

    var account = accountRepository.findById(accountId).orElseThrow(AccountNotFoundException::new);
    accountRepository.delete(account);
    return overviewOf(client);
  }

  /**
   * Uploads a statement, replacing any previous one.
   *
   * @throws AlreadySubmittedException the client has submitted
   * @throws AccountNotFoundException the client has no such account
   * @throws StatementDatedInFutureException the statement is dated after today
   */
  @Transactional
  public AccountsOverview uploadStatement(UUID accountId, Statement statement) {
    var client = clientForUpdate();
    client.requireNotSubmitted();

    var account = accountRepository.findById(accountId).orElseThrow(AccountNotFoundException::new);
    account.attach(statement, today());
    return overviewOf(client);
  }

  /**
   * @throws AlreadySubmittedException the client has already submitted
   * @throws NotReadyToSubmitException there are Blockers, listed in the exception
   */
  @Transactional
  public AccountsOverview submit() {
    // Read the clock once, so the moment and the business date always agree.
    var now = clock.instant();
    var today = LocalDate.ofInstant(now, clock.getZone());
    var client = clientForUpdate();

    var summaries = accountRepository.summaries();
    client.submit(now, today, summaries);
    LOG.info("Client submitted {} accounts", summaries.size());
    return AccountsOverview.of(client.submission(), summaries, today);
  }

  /** The accounts as they stand, read through a projection. Hibernate first writes any change. */
  private AccountsOverview overviewOf(Client client) {
    return AccountsOverview.of(client.submission(), accountRepository.summaries(), today());
  }

  /** There is one client, see {@link Client#ID}. */
  private Client client() {
    return clientRepository.findById(Client.ID).orElseThrow();
  }

  /** The client with its row locked until the transaction ends. */
  private Client clientForUpdate() {
    return clientRepository.findForUpdateById(Client.ID).orElseThrow();
  }

  /**
   * The providers with these ids, each once and in the order given, read in one query.
   *
   * @throws UnknownProviderException an id is not in the catalogue
   */
  private List<Provider> providers(List<ProviderId> ids) {
    var wanted = ids.stream().distinct().toList();
    var found =
        providerRepository.findAllByIdIn(wanted.stream().map(ProviderId::value).toList()).stream()
            .collect(Collectors.toMap(Provider::id, Function.identity()));

    for (var id : wanted) {
      if (!found.containsKey(id)) {
        throw new UnknownProviderException(id);
      }
    }

    return wanted.stream().map(found::get).toList();
  }

  private LocalDate today() {
    return LocalDate.now(clock);
  }
}
