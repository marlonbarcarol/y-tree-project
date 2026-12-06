package com.ytree.accountmanagement.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ytree.accountmanagement.domain.AccountsOverview.AccountOverview;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccountsOverviewTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);

  private static final Provider BARCLAYS = new Provider(new ProviderId("barclays"), "Barclays");
  private static final Provider HSBC = new Provider(new ProviderId("hsbc"), "HSBC");

  private final AccountSummary barclays =
      new AccountSummary(UUID.randomUUID(), BARCLAYS, new Statement("b.pdf", TODAY.minusMonths(2)));
  private final AccountSummary hsbc = new AccountSummary(UUID.randomUUID(), HSBC, null);

  @Test
  void whenNotSubmittedThenEachAccountHasItsStatusAsOfToday() {
    var overview = AccountsOverview.of(null, List.of(barclays, hsbc), TODAY);

    assertThat(overview.submission()).isNull();
    assertThat(overview.accounts())
        .containsExactly(
            new AccountOverview(barclays.id(), BARCLAYS, barclays.statement(), Status.UPLOADED),
            new AccountOverview(hsbc.id(), HSBC, null, Status.MISSING));
  }

  @Test
  void whenTimePassesWithoutASubmissionThenAStatementTurnsOutdated() {
    var overview = AccountsOverview.of(null, List.of(barclays), TODAY.plusMonths(6));

    assertThat(overview.accounts())
        .extracting(AccountOverview::status)
        .containsExactly(Status.OUTDATED);
  }

  @Test
  void whenSubmittedThenStatusesStayAsOfTheSubmissionDate() {
    var submission = new Submission(Instant.parse("2026-12-05T12:00:00Z"), TODAY);

    var muchLater = AccountsOverview.of(submission, List.of(barclays), TODAY.plusMonths(6));

    assertThat(muchLater.submission()).isEqualTo(submission);
    assertThat(muchLater.accounts())
        .extracting(AccountOverview::status)
        .containsExactly(Status.UPLOADED);
  }
}
