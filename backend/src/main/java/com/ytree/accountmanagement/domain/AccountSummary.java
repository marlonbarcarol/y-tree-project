package com.ytree.accountmanagement.domain;

import java.time.LocalDate;
import java.util.UUID;

/**
 * What the accounts list shows of one Account. A projection: {@link AccountRepository#summaries}
 * reads exactly these values in one query, without loading the Account entities.
 *
 * @param statement null when the account has no statement yet
 */
public record AccountSummary(UUID id, Provider provider, Statement statement) {

  /** Derived, never stored, because a statement goes out of date as time passes. */
  public Status statusOn(LocalDate date) {
    if (statement == null) {
      return Status.MISSING;
    }
    return statement.isCurrentOn(date) ? Status.UPLOADED : Status.OUTDATED;
  }
}
