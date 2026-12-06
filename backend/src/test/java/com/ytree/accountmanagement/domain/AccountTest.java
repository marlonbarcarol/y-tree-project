package com.ytree.accountmanagement.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ytree.accountmanagement.domain.exception.StatementDatedInFutureException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class AccountTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);
  private static final Provider HSBC = new Provider(new ProviderId("hsbc"), "HSBC");

  private final Account account = Account.open(new Client(), HSBC);

  @Test
  void whenAnAccountIsOpenedThenItHasItsProviderAndNoStatement() {
    assertThat(account.provider()).isEqualTo(HSBC);
    assertThat(account.statement()).isNull();
  }

  @Test
  void whenAStatementDatedTodayIsAttachedThenTheAccountHoldsIt() {
    account.attach(statementDated(TODAY), TODAY);

    assertThat(account.statement()).isEqualTo(statementDated(TODAY));
  }

  @Test
  void whenAnOldStatementIsAttachedThenItIsAccepted() {
    var fiveMonthsOld = statementDated(TODAY.minusMonths(5));

    account.attach(fiveMonthsOld, TODAY);

    assertThat(account.statement()).isEqualTo(fiveMonthsOld);
  }

  @Test
  void whenANewStatementIsAttachedThenItReplacesTheOldOne() {
    account.attach(statementDated(LocalDate.of(2026, 1, 1)), TODAY);
    account.attach(statementDated(TODAY), TODAY);

    assertThat(account.statement()).isEqualTo(statementDated(TODAY));
  }

  @Test
  void whenTheStatementIsDatedInTheFutureThenItIsRejectedAndThePreviousOneIsKept() {
    account.attach(statementDated(TODAY), TODAY);

    assertThatThrownBy(() -> account.attach(statementDated(TODAY.plusDays(1)), TODAY))
        .isInstanceOf(StatementDatedInFutureException.class);
    assertThat(account.statement()).isEqualTo(statementDated(TODAY));
  }

  private static Statement statementDated(LocalDate date) {
    return new Statement("statement.pdf", date);
  }
}
