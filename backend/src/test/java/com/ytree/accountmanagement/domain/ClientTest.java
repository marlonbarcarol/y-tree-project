package com.ytree.accountmanagement.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ytree.accountmanagement.domain.Blocker.Reason;
import com.ytree.accountmanagement.domain.exception.AlreadySubmittedException;
import com.ytree.accountmanagement.domain.exception.NotReadyToSubmitException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ClientTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);
  private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");

  private static final Provider BARCLAYS = new Provider(new ProviderId("barclays"), "Barclays");
  private static final Provider HSBC = new Provider(new ProviderId("hsbc"), "HSBC");
  private static final Provider MONZO = new Provider(new ProviderId("monzo"), "Monzo");

  private final Client client = new Client();

  @Nested
  class Submit {

    @Test
    void whenAnAccountIsMissingOrOutdatedThenItIsRejectedListingEachBlocker() {
      var missing = account(BARCLAYS, null);
      var outdated = account(HSBC, TODAY.minusMonths(5));
      var current = account(MONZO, TODAY);

      assertThatThrownBy(() -> client.submit(NOW, TODAY, List.of(missing, outdated, current)))
          .isInstanceOfSatisfying(
              NotReadyToSubmitException.class,
              exception ->
                  assertThat(exception.blockers())
                      .containsExactly(
                          new Blocker(Reason.MISSING, missing.id(), BARCLAYS),
                          new Blocker(Reason.OUTDATED, outdated.id(), HSBC)));
      assertThat(client.submission()).isNull();
    }

    @Test
    void whenThereAreNoAccountsThenItIsRejected() {
      assertThatThrownBy(() -> client.submit(NOW, TODAY, List.of()))
          .isInstanceOfSatisfying(
              NotReadyToSubmitException.class,
              exception ->
                  assertThat(exception.blockers())
                      .extracting(Blocker::reason)
                      .containsExactly(Reason.NO_ACCOUNTS));
    }

    @Test
    void whenEveryStatementIsCurrentThenItSucceeds() {
      client.submit(NOW, TODAY, List.of(account(BARCLAYS, TODAY), account(HSBC, TODAY)));

      assertThat(client.submission()).isEqualTo(new Submission(NOW, TODAY));
    }
  }

  @Nested
  class RequireNotSubmitted {

    @Test
    void whenTheClientHasNotSubmittedThenChangesAreAllowed() {
      assertThatCode(client::requireNotSubmitted).doesNotThrowAnyException();
    }

    @Test
    void whenTheClientHasSubmittedThenNothingCanChangeOrBeSubmittedAgain() {
      var accounts = List.of(account(BARCLAYS, TODAY));
      client.submit(NOW, TODAY, accounts);

      assertThatThrownBy(client::requireNotSubmitted).isInstanceOf(AlreadySubmittedException.class);
      assertThatThrownBy(() -> client.submit(NOW.plusSeconds(60), TODAY, accounts))
          .isInstanceOf(AlreadySubmittedException.class);
      assertThat(client.submission()).isEqualTo(new Submission(NOW, TODAY));
    }
  }

  /** An account whose statement has this date, or no statement when the date is null. */
  private static AccountSummary account(Provider provider, LocalDate statementDate) {
    var statement = statementDate == null ? null : new Statement("statement.pdf", statementDate);
    return new AccountSummary(UUID.randomUUID(), provider, statement);
  }
}
