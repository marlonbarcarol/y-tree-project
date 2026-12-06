package com.ytree.accountmanagement.domain.exception;

/** The statement date is after today. */
public final class StatementDatedInFutureException extends DomainException {

  public StatementDatedInFutureException() {
    super("The statement date cannot be in the future.");
  }
}
