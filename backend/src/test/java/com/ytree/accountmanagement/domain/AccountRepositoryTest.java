package com.ytree.accountmanagement.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ytree.accountmanagement.TestcontainersConfiguration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

/**
 * The Account's mapping and queries, against a real PostgreSQL with the migrations applied, so it
 * starts with the demo client's four accounts. Each test is a transaction that is rolled back at
 * the end. A change is flushed and Hibernate's memory cleared before reading again, so what is read
 * really comes back from the database.
 */
@DataJpaTest
@Import(TestcontainersConfiguration.class)
class AccountRepositoryTest {

  /** The seed's dates are relative to the day the migration ran, which is today. */
  private static final LocalDate TODAY = LocalDate.now(ZoneOffset.UTC);

  @Autowired private AccountRepository accountRepository;
  @Autowired private ClientRepository clientRepository;
  @Autowired private ProviderRepository providerRepository;
  @Autowired private TestEntityManager entityManager;

  @Test
  void whenTheMigrationsHaveRunThenTheDemoAccountsAreSummarisedInTheOrderAdded() {
    var summaries = accountRepository.summaries();

    assertThat(summaries)
        .extracting(account -> account.provider().name())
        .containsExactly("Barclays", "HSBC", "Vanguard", "Fidelity");
    assertThat(summaries)
        .extracting(AccountSummary::statement)
        .containsExactly(
            new Statement("barclays_statement.pdf", TODAY.minusMonths(1)),
            null,
            new Statement("old_statement.pdf", TODAY.minusMonths(5)),
            new Statement("fidelity_q3.pdf", TODAY.minusMonths(2)));
    assertThat(summaries)
        .extracting(AccountSummary::id)
        .doesNotContainNull()
        .doesNotHaveDuplicates();
  }

  @Test
  void whenAccountsAreSavedThenTheyAreListedLastInTheOrderSavedWithNoStatement() {
    var client = clientRepository.findById(Client.ID).orElseThrow();
    accountRepository.save(Account.open(client, provider("monzo")));
    accountRepository.save(Account.open(client, provider("aj-bell")));

    var stored = storedSummaries();

    assertThat(stored)
        .extracting(account -> account.provider().name())
        .containsExactly("Barclays", "HSBC", "Vanguard", "Fidelity", "Monzo", "AJ Bell");
    assertThat(stored.getLast().statement()).isNull();
  }

  @Test
  void whenAnAccountIsDeletedThenTheOthersKeepTheirOrder() {
    accountRepository.delete(accountRepository.findById(idOfAccountWith("barclays")).orElseThrow());

    assertThat(storedSummaries())
        .extracting(account -> account.provider().id().value())
        .containsExactly("hsbc", "vanguard", "fidelity");
  }

  @Test
  void whenAStatementIsAttachedThenItIsStoredInPlaceOfTheOldOne() {
    var newStatement = new Statement("new.pdf", TODAY);
    for (var providerId : List.of("hsbc", "vanguard")) {
      accountRepository
          .findById(idOfAccountWith(providerId))
          .orElseThrow()
          .attach(newStatement, TODAY);
    }

    assertThat(storedSummaries())
        .filteredOn(account -> List.of("HSBC", "Vanguard").contains(account.provider().name()))
        .extracting(AccountSummary::statement)
        .containsExactly(newStatement, newStatement);
  }

  @Test
  void whenAskedWhichProvidersAreHeldThenOnlyThoseWithAnAccountInTheOrderAdded() {
    var asked = List.of(provider("monzo"), provider("hsbc"), provider("barclays"));

    assertThat(accountRepository.providersHeldAmong(asked))
        .containsExactly(provider("barclays"), provider("hsbc"));
  }

  @Test
  void whenProvidersAreLookedUpByIdThenOnlyThoseInTheCatalogueAreFound() {
    assertThat(providerRepository.findAllByIdIn(List.of("monzo", "no-such-bank", "hsbc")))
        .extracting(Provider::name)
        .containsExactlyInAnyOrder("Monzo", "HSBC");
  }

  @Test
  void whenNoAccountHasTheIdThenNoneIsFound() {
    assertThat(accountRepository.findById(UUID.randomUUID())).isEmpty();
  }

  private List<AccountSummary> storedSummaries() {
    entityManager.flush();
    entityManager.clear();
    return accountRepository.summaries();
  }

  private UUID idOfAccountWith(String providerId) {
    return accountRepository.summaries().stream()
        .filter(account -> account.provider().id().value().equals(providerId))
        .findFirst()
        .orElseThrow()
        .id();
  }

  private Provider provider(String id) {
    return providerRepository.findAllByIdIn(List.of(id)).getFirst();
  }
}
