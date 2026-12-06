package com.ytree.accountmanagement.domain.exception;

import com.ytree.accountmanagement.domain.ProviderId;

/** No provider in the catalogue has this id. */
public final class UnknownProviderException extends DomainException {

  public UnknownProviderException(ProviderId providerId) {
    super("Unknown provider: " + providerId.value() + ".");
  }
}
