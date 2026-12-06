package com.ytree.accountmanagement.domain;

import jakarta.persistence.Embeddable;
import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

/**
 * A statement is only a file name and the date printed on it: there is no real file handling.
 * Stored in its account's row.
 *
 * @param statementDate the date printed on the statement, as entered by the client. It alone
 *     decides whether the statement is recent enough to count.
 */
@Embeddable
public record Statement(String fileName, LocalDate statementDate) {

  /** How old a statement may be and still count. */
  public static final Period MAX_AGE = Period.ofMonths(3);

  public Statement {
    Objects.requireNonNull(fileName, "fileName");
    Objects.requireNonNull(statementDate, "statementDate");
    if (fileName.isBlank()) {
      throw new IllegalArgumentException("file name must not be blank");
    }
  }

  /**
   * Current up to and including exactly 3 calendar months after the statement date.
   *
   * <p>Assumption (see NOTES.md): at a month end this rounds down to the last day of the month, so
   * a statement dated 30 Nov counts until 28 Feb and is Outdated from 1 Mar.
   */
  public boolean isCurrentOn(LocalDate date) {
    return !statementDate.plus(MAX_AGE).isBefore(date);
  }

  public boolean isDatedAfter(LocalDate date) {
    return statementDate.isAfter(date);
  }
}
