package com.ytree.accountmanagement.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccountSummaryTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);

  @Test
  void whenThereIsNoStatementThenMissing() {
    assertThat(account(null).statusOn(TODAY)).isEqualTo(Status.MISSING);
  }

  @Test
  void whenTheStatementIsExactlyThreeMonthsOldThenUploaded() {
    assertThat(accountDated(LocalDate.of(2026, 9, 5)).statusOn(TODAY)).isEqualTo(Status.UPLOADED);
  }

  @Test
  void whenTheStatementIsADayOlderThanThreeMonthsThenOutdated() {
    assertThat(accountDated(LocalDate.of(2026, 9, 4)).statusOn(TODAY)).isEqualTo(Status.OUTDATED);
  }

  @Test
  void whenTimePassesThenAnUploadedStatementBecomesOutdatedWithoutAnyChange() {
    var account = accountDated(LocalDate.of(2026, 9, 5));

    assertThat(account.statusOn(TODAY.plusDays(1))).isEqualTo(Status.OUTDATED);
  }

  /** Assumption in NOTES.md: 30 Feb doesn't exist, so "3 months after 30 Nov" is 28 Feb. */
  @Test
  void whenTheStatementIsDatedAtAMonthEndThenThreeMonthsLaterRoundsDownToTheLastDayOfTheMonth() {
    var account = accountDated(LocalDate.of(2026, 11, 30));

    assertThat(account.statusOn(LocalDate.of(2027, 2, 28))).isEqualTo(Status.UPLOADED);
    assertThat(account.statusOn(LocalDate.of(2027, 3, 1))).isEqualTo(Status.OUTDATED);
  }

  private static AccountSummary accountDated(LocalDate statementDate) {
    return account(new Statement("statement.pdf", statementDate));
  }

  private static AccountSummary account(Statement statement) {
    var hsbc = new Provider(new ProviderId("hsbc"), "HSBC");
    return new AccountSummary(UUID.randomUUID(), hsbc, statement);
  }
}
