package com.ytree.accountmanagement.domain.exception;

/** The client has no such account, for example because it was removed in another tab. */
public final class AccountNotFoundException extends DomainException {

  public AccountNotFoundException() {
    super("This account no longer exists. It may have been removed.");
  }
}
