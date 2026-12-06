package com.ytree.accountmanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.ytree.accountmanagement.domain.Account;
import com.ytree.accountmanagement.domain.AccountRepository;
import com.ytree.accountmanagement.domain.AccountSummary;
import com.ytree.accountmanagement.domain.AccountsOverview.AccountOverview;
import com.ytree.accountmanagement.domain.Client;
import com.ytree.accountmanagement.domain.ClientRepository;
import com.ytree.accountmanagement.domain.Provider;
import com.ytree.accountmanagement.domain.ProviderId;
import com.ytree.accountmanagement.domain.ProviderRepository;
import com.ytree.accountmanagement.domain.Statement;
import com.ytree.accountmanagement.domain.Status;
import com.ytree.accountmanagement.domain.Submission;
import com.ytree.accountmanagement.domain.exception.AccountNotFoundException;
import com.ytree.accountmanagement.domain.exception.AlreadySubmittedException;
import com.ytree.accountmanagement.domain.exception.NotReadyToSubmitException;
import com.ytree.accountmanagement.domain.exception.ProviderAlreadyHeldException;
import com.ytree.accountmanagement.domain.exception.StatementDatedInFutureException;
import com.ytree.accountmanagement.domain.exception.UnknownProviderException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** The use cases on their own, with the three repositories mocked instead of PostgreSQL. */
class AccountServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);

  private static final Provider HSBC = new Provider(new ProviderId("hsbc"), "HSBC");
  private static final Provider MONZO = new Provider(new ProviderId("monzo"), "Monzo");

  private final MovableClock clock = new MovableClock(NOW);
  private final ClientRepository clientRepository = mock(ClientRepository.class);
  private final AccountRepository accountRepository = mock(AccountRepository.class);
  private final ProviderRepository providerRepository = mock(ProviderRepository.class);
  private final AccountService service =
      new AccountService(clientRepository, accountRepository, providerRepository, clock);

  private final Client client = new Client();
  private final UUID accountId = UUID.randomUUID();
  private final Account account = Account.open(client, HSBC);

  @BeforeEach
  void stubTheRepositories() {
    given(clientRepository.findById(Client.ID)).willReturn(Optional.of(client));
    given(clientRepository.findForUpdateById(Client.ID)).willReturn(Optional.of(client));
    given(providerRepository.findAllByIdIn(any()))
        .willAnswer(invocation -> {
          Collection<String> ids = invocation.getArgument(0);
          return Stream.of(HSBC, MONZO).filter(p -> ids.contains(p.id().value())).toList();
        });
    given(accountRepository.findById(accountId)).willReturn(Optional.of(account));
  }

  @Nested
  class Overview {

    @Test
    void whenTheDayChangesThenStatusesAreDerivedFromTheNewDate() {
      storedAccounts(summary(HSBC, LocalDate.of(2026, 9, 5)));

      assertThat(statuses()).containsExactly(Status.UPLOADED);
      clock.setInstant(NOW.plusSeconds(24 * 60 * 60));
      assertThat(statuses()).containsExactly(Status.OUTDATED);
    }

    @Test
    void whenTheClientHasSubmittedThenStatusesStayAsOfThatDay() {
      storedAccounts(summary(HSBC, LocalDate.of(2026, 9, 5)));
      service.submit();

      clock.setInstant(Instant.parse("2027-06-05T12:00:00Z"));

      assertThat(statuses()).containsExactly(Status.UPLOADED);
      assertThat(service.overview().submission()).isEqualTo(new Submission(NOW, TODAY));
    }
  }

  @Nested
  class AddAccounts {

    @Test
    void whenProvidersAreAddedThenAnAccountIsSavedForEachInTheOrderGiven() {
      service.addAccounts(ids("monzo", "hsbc"));

      assertThat(savedAccounts()).extracting(Account::provider).containsExactly(MONZO, HSBC);
    }

    @Test
    void whenAProviderIsPickedTwiceThenItIsAddedOnce() {
      service.addAccounts(ids("monzo", "monzo"));

      assertThat(savedAccounts()).extracting(Account::provider).containsExactly(MONZO);
    }

    @Test
    void whenAProviderIdIsUnknownThenNothingIsAdded() {
      assertThatThrownBy(() -> service.addAccounts(ids("monzo", "no-such-bank")))
          .isInstanceOf(UnknownProviderException.class)
          .hasMessage("Unknown provider: no-such-bank.");

      then(accountRepository).should(never()).save(any());
    }

    @Test
    void whenAnyProviderIsAlreadyHeldThenNothingIsAdded() {
      given(accountRepository.providersHeldAmong(List.of(MONZO, HSBC))).willReturn(List.of(HSBC));

      assertThatThrownBy(() -> service.addAccounts(ids("monzo", "hsbc")))
          .isInstanceOf(ProviderAlreadyHeldException.class)
          .hasMessage("You already added HSBC. Nothing was added.");

      then(accountRepository).should(never()).save(any());
    }
  }

  @Nested
  class RemoveAccount {

    @Test
    void whenAnAccountIsRemovedThenItIsDeleted() {
      service.removeAccount(accountId);

      then(accountRepository).should().delete(account);
    }

    @Test
    void whenTheAccountDoesNotExistThenNotFoundAndNothingIsDeleted() {
      assertThatThrownBy(() -> service.removeAccount(UUID.randomUUID()))
          .isInstanceOf(AccountNotFoundException.class);

      then(accountRepository).should(never()).delete(any());
    }
  }

  @Nested
  class UploadStatement {

    @Test
    void whenAStatementIsUploadedThenTheAccountHoldsIt() {
      var statement = new Statement("hsbc.pdf", LocalDate.of(2026, 12, 1));

      service.uploadStatement(accountId, statement);

      assertThat(account.statement()).isEqualTo(statement);
    }

    @Test
    void whenTheAccountDoesNotExistThenNotFound() {
      var statement = new Statement("hsbc.pdf", LocalDate.of(2026, 12, 1));

      assertThatThrownBy(() -> service.uploadStatement(UUID.randomUUID(), statement))
          .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void whenItIsTomorrowInLondonButNotInUtcThenAStatementDatedTomorrowIsInTheFuture() {
      // 23:30 UTC on 5 Jul is already 00:30 on 6 Jul in London (BST), but "today" is the UTC date.
      clock.setInstant(Instant.parse("2026-07-05T23:30:00Z"));
      var datedTomorrow = new Statement("hsbc.pdf", LocalDate.of(2026, 7, 6));

      assertThatThrownBy(() -> service.uploadStatement(accountId, datedTomorrow))
          .isInstanceOf(StatementDatedInFutureException.class);
      assertThat(account.statement()).isNull();
    }
  }

  @Nested
  class Submit {

    @Test
    void whenAnAccountStillNeedsAStatementThenItIsRejectedAndNothingIsSubmitted() {
      storedAccounts(summary(HSBC, null));

      assertThatThrownBy(service::submit).isInstanceOf(NotReadyToSubmitException.class);
      assertThat(client.submission()).isNull();
    }

    @Test
    void whenEveryStatementIsCurrentThenTheSubmissionHasTheMomentAndItsUtcDate() {
      storedAccounts(summary(HSBC, TODAY));

      var overview = service.submit();

      assertThat(overview.submission()).isEqualTo(new Submission(NOW, TODAY));
      assertThat(client.submission()).isEqualTo(new Submission(NOW, TODAY));
    }
  }

  @Nested
  class AfterSubmission {

    @BeforeEach
    void submit() {
      storedAccounts(summary(HSBC, TODAY));
      service.submit();
    }

    @Test
    void whenAnythingChangesThenItIsRefusedAndNothingIsStored() {
      var statement = new Statement("hsbc.pdf", TODAY);

      assertThatThrownBy(() -> service.addAccounts(ids("monzo")))
          .isInstanceOf(AlreadySubmittedException.class);
      assertThatThrownBy(() -> service.removeAccount(accountId))
          .isInstanceOf(AlreadySubmittedException.class);
      assertThatThrownBy(() -> service.uploadStatement(accountId, statement))
          .isInstanceOf(AlreadySubmittedException.class);
      assertThatThrownBy(service::submit).isInstanceOf(AlreadySubmittedException.class);

      then(accountRepository).should(never()).save(any());
      then(accountRepository).should(never()).delete(any());
      assertThat(account.statement()).isNull();
    }
  }

  /**
   * The lock is what keeps two changes from interleaving, see ClientRepositoryTest. It only works
   * when it is taken before the accounts are read.
   */
  @Test
  void whenAnythingChangesThenTheClientsRowIsLockedBeforeTheAccountsAreRead() {
    storedAccounts(summary(HSBC, TODAY));
    var order = inOrder(clientRepository, accountRepository);

    service.addAccounts(ids("monzo"));
    order.verify(clientRepository).findForUpdateById(Client.ID);
    order.verify(accountRepository).providersHeldAmong(any());

    service.uploadStatement(accountId, new Statement("hsbc.pdf", TODAY));
    order.verify(clientRepository).findForUpdateById(Client.ID);
    order.verify(accountRepository).findById(accountId);

    service.removeAccount(accountId);
    order.verify(clientRepository).findForUpdateById(Client.ID);
    order.verify(accountRepository).findById(accountId);

    service.submit();
    order.verify(clientRepository).findForUpdateById(Client.ID);
    order.verify(accountRepository).summaries();

    then(clientRepository).should(never()).findById(Client.ID);
  }

  private void storedAccounts(AccountSummary... summaries) {
    given(accountRepository.summaries()).willReturn(List.of(summaries));
  }

  private List<Status> statuses() {
    return service.overview().accounts().stream().map(AccountOverview::status).toList();
  }

  private List<Account> savedAccounts() {
    var saved = ArgumentCaptor.forClass(Account.class);
    then(accountRepository).should(atLeastOnce()).save(saved.capture());
    return saved.getAllValues();
  }

  /** An account whose statement has this date, or no statement when the date is null. */
  private static AccountSummary summary(Provider provider, LocalDate statementDate) {
    var statement = statementDate == null ? null : new Statement("statement.pdf", statementDate);
    return new AccountSummary(UUID.randomUUID(), provider, statement);
  }

  private static List<ProviderId> ids(String... ids) {
    return Arrays.stream(ids).map(ProviderId::new).toList();
  }

  /** A clock the test can move, to show what time passing does. */
  private static final class MovableClock extends Clock {

    private Instant instant;

    MovableClock(Instant instant) {
      this.instant = instant;
    }

    void setInstant(Instant instant) {
      this.instant = instant;
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return Clock.fixed(instant, zone == null ? ZoneOffset.UTC : zone);
    }

    @Override
    public Instant instant() {
      return instant;
    }
  }
}
