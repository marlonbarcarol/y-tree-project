package com.ytree.accountmanagement.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * A read-only snapshot of the client's accounts with their statuses.
 *
 * @param submission null until the client has submitted
 * @param accounts in the order they were added
 */
public record AccountsOverview(Submission submission, List<AccountOverview> accounts) {

  public AccountsOverview {
    accounts = List.copyOf(accounts);
  }

  /**
   * One account as it stands.
   *
   * @param statement null when the account has no statement yet
   */
  public record AccountOverview(UUID id, Provider provider, Statement statement, Status status) {}

  /**
   * The accounts with their statuses as of today, or as of the submission date once submitted, so a
   * submitted statement never turns Outdated afterwards.
   *
   * @param submission null until the client has submitted
   */
  public static AccountsOverview of(
      Submission submission, List<AccountSummary> accounts, LocalDate today) {
    var statusDate = submission == null ? today : submission.statusDate();
    var overview =
        accounts.stream()
            .map(account ->
                new AccountOverview(
                    account.id(),
                    account.provider(),
                    account.statement(),
                    account.statusOn(statusDate)))
            .toList();
    return new AccountsOverview(submission, overview);
  }
}
