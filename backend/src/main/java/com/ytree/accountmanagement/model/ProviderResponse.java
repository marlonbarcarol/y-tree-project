package com.ytree.accountmanagement.model;

import com.ytree.accountmanagement.domain.Provider;

public record ProviderResponse(String id, String name) {

  public static ProviderResponse from(Provider provider) {
    return new ProviderResponse(provider.id().value(), provider.name());
  }
}
