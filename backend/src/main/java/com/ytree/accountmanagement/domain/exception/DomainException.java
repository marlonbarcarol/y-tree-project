package com.ytree.accountmanagement.domain.exception;

/**
 * A domain rule refused the request. It knows nothing about HTTP: the web layer decides how each
 * one is answered. Sealed, so that mapping is checked to be complete at compile time.
 */
public abstract sealed class DomainException extends RuntimeException
    permits AccountNotFoundException,
        AlreadySubmittedException,
        NotReadyToSubmitException,
        ProviderAlreadyHeldException,
        StatementDatedInFutureException,
        UnknownProviderException {

  protected DomainException(String message) {
    super(message);
  }
}
