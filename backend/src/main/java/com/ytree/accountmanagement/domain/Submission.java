package com.ytree.accountmanagement.domain;

import jakarta.persistence.Embeddable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * The client's final hand-over of their Accounts and Statements. Stored in the client's row.
 *
 * @param submittedAt when it was made
 * @param statusDate the business date it was made on. Statuses are frozen as of this date, so a
 *     submitted statement never turns Outdated afterwards.
 */
@Embeddable
public record Submission(Instant submittedAt, LocalDate statusDate) {

  public Submission {
    Objects.requireNonNull(submittedAt, "submittedAt");
    Objects.requireNonNull(statusDate, "statusDate");
  }
}
