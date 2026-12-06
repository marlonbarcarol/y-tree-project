package com.ytree.accountmanagement.domain;

import com.ytree.accountmanagement.domain.exception.AlreadySubmittedException;
import com.ytree.accountmanagement.domain.exception.NotReadyToSubmitException;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * The person being onboarded. It holds their Submission once made, and guards the two rules about
 * it: a Submission only when there are no Blockers, and nothing changes after it.
 *
 * <p>A JPA entity. Its row is also what a change locks, see {@link
 * ClientRepository#findForUpdateById}.
 */
@Entity
public class Client {

  /** There is one client, since sign-in and multiple clients are out of scope. */
  public static final long ID = 1;

  @Id private long id = ID;

  /** Null until the client submits. */
  private Submission submission;

  /** Null until the client submits. */
  public Submission submission() {
    return submission;
  }

  /**
   * Call it before any change to the client's accounts or statements.
   *
   * @throws AlreadySubmittedException the client has submitted
   */
  public void requireNotSubmitted() {
    if (submission != null) {
      throw new AlreadySubmittedException();
    }
  }

  /**
   * Never accepts an incomplete set.
   *
   * @param now when the client submits
   * @param today the business date at that moment. Statuses are frozen as of this date.
   * @param accounts every account the client has
   * @throws AlreadySubmittedException the client has already submitted
   * @throws NotReadyToSubmitException there are Blockers, listed in the exception
   */
  public void submit(Instant now, LocalDate today, List<AccountSummary> accounts) {
    requireNotSubmitted();
    var blockers = blockersOn(today, accounts);
    if (!blockers.isEmpty()) {
      throw new NotReadyToSubmitException(blockers);
    }
    submission = new Submission(now, today);
  }

  /** Every reason these accounts cannot be submitted on this date. Empty when they can. */
  private static List<Blocker> blockersOn(LocalDate today, List<AccountSummary> accounts) {
    if (accounts.isEmpty()) {
      return List.of(Blocker.noAccounts());
    }
    return accounts.stream()
        .filter(account -> account.statusOn(today) != Status.UPLOADED)
        .map(account -> Blocker.of(account, account.statusOn(today)))
        .toList();
  }
}
