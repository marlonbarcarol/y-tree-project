package com.ytree.accountmanagement.domain.exception;

import com.ytree.accountmanagement.domain.Provider;
import java.util.List;
import java.util.stream.Collectors;

/** The client already has an account with one of these providers, so nothing was added. */
public final class ProviderAlreadyHeldException extends DomainException {

  public ProviderAlreadyHeldException(List<Provider> alreadyHeld) {
    super("You already added " + names(alreadyHeld) + ". Nothing was added.");
  }

  private static String names(List<Provider> providers) {
    return providers.stream().map(Provider::name).collect(Collectors.joining(", "));
  }
}
