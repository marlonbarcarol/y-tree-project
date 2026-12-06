package com.ytree.accountmanagement.domain.exception;

/** The client has submitted, so their accounts can no longer change. */
public final class AlreadySubmittedException extends DomainException {

  public AlreadySubmittedException() {
    super("Your accounts have already been submitted and can no longer change.");
  }
}
