package com.ytree.accountmanagement.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * A reason the client cannot submit yet. A value, so it carries the account's id and provider
 * rather than the account itself.
 *
 * @param accountId the account that blocks, or {@code null} for {@link Reason#NO_ACCOUNTS}
 * @param provider that account's provider, or {@code null} for {@link Reason#NO_ACCOUNTS}
 */
public record Blocker(Reason reason, UUID accountId, Provider provider) {

  public enum Reason {
    MISSING,
    OUTDATED,
    NO_ACCOUNTS
  }

  public Blocker {
    Objects.requireNonNull(reason, "reason");
    var aboutAnAccount = reason != Reason.NO_ACCOUNTS;
    if (aboutAnAccount != (accountId != null) || aboutAnAccount != (provider != null)) {
      throw new IllegalArgumentException(
          "NO_ACCOUNTS takes no account or provider, every other reason needs both");
    }
  }

  /** The blocker for an account that is Missing or Outdated. */
  static Blocker of(AccountSummary account, Status status) {
    var reason =
        switch (status) {
          case MISSING -> Reason.MISSING;
          case OUTDATED -> Reason.OUTDATED;
          case UPLOADED -> throw new IllegalArgumentException("an Uploaded account blocks nothing");
        };
    return new Blocker(reason, account.id(), account.provider());
  }

  static Blocker noAccounts() {
    return new Blocker(Reason.NO_ACCOUNTS, null, null);
  }
}
