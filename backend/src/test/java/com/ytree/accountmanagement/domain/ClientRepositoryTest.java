package com.ytree.accountmanagement.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ytree.accountmanagement.TestcontainersConfiguration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The Client's mapping and its row lock, against a real PostgreSQL with the migrations applied, so
 * it starts with the demo client. Each test is a transaction that is rolled back at the end, except
 * the lock test.
 */
@DataJpaTest
@Import(TestcontainersConfiguration.class)
class ClientRepositoryTest {

  private static final LocalDate TODAY = LocalDate.now(ZoneOffset.UTC);
  private static final Instant NOW = TODAY.atTime(12, 0).toInstant(ZoneOffset.UTC);

  @Autowired private ClientRepository clientRepository;
  @Autowired private AccountRepository accountRepository;
  @Autowired private ProviderRepository providerRepository;
  @Autowired private TestEntityManager entityManager;
  @Autowired private PlatformTransactionManager transactionManager;

  @Test
  void whenTheMigrationsHaveRunThenTheDemoClientHasNotSubmitted() {
    assertThat(clientRepository.findById(Client.ID).orElseThrow().submission()).isNull();
  }

  @Test
  void whenTheClientSubmitsThenTheSubmissionIsStored() {
    var hsbc = providerRepository.findAllByIdIn(List.of("hsbc")).getFirst();
    var current = new AccountSummary(UUID.randomUUID(), hsbc, new Statement("hsbc.pdf", TODAY));
    clientRepository
        .findForUpdateById(Client.ID)
        .orElseThrow()
        .submit(NOW, TODAY, List.of(current));
    entityManager.flush();
    entityManager.clear();

    assertThat(clientRepository.findById(Client.ID).orElseThrow().submission())
        .isEqualTo(new Submission(NOW, TODAY));
  }

  /**
   * Runs outside the test's transaction, so each change commits on its own. The second change waits
   * for the first's lock, then sees its result.
   */
  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void whenTwoChangesRunAtOnceThenTheSecondWaitsAndSeesTheFirst() throws Exception {
    var transaction = new TransactionTemplate(transactionManager);
    var firstHasTheClient = new CountDownLatch(1);
    var monzo = providerRepository.findAllByIdIn(List.of("monzo")).getFirst();
    // The first change locks the client, then takes its time before adding Monzo.
    var first =
        CompletableFuture.runAsync(() ->
            transaction.executeWithoutResult(status -> {
              var client = clientRepository.findForUpdateById(Client.ID).orElseThrow();
              firstHasTheClient.countDown();
              pause();
              accountRepository.save(Account.open(client, monzo));
            }));
    try {
      assertThat(firstHasTheClient.await(5, TimeUnit.SECONDS)).isTrue();

      // Without the lock, the second would not see Monzo yet and would add it a second time.
      var heldWhenTheSecondGetsTheLock =
          transaction.execute(status -> {
            clientRepository.findForUpdateById(Client.ID).orElseThrow();
            return accountRepository.providersHeldAmong(List.of(monzo));
          });
      assertThat(heldWhenTheSecondGetsTheLock).containsExactly(monzo);
      first.get(5, TimeUnit.SECONDS);
    } finally {
      // This test commits, so once the first change is over it puts the accounts back as the other
      // tests expect them.
      first.exceptionally(error -> null).join();
      transaction.executeWithoutResult(status ->
          accountRepository.summaries().stream()
              .filter(account -> account.provider().equals(monzo))
              .forEach(account ->
                  accountRepository.delete(
                      accountRepository.findById(account.id()).orElseThrow())));
    }
  }

  private static void pause() {
    try {
      Thread.sleep(500);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }
}
