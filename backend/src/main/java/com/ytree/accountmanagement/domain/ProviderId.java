package com.ytree.accountmanagement.domain;

import java.util.Objects;

/** Identifies a Provider in the catalogue, such as {@code "barclays"}. */
public record ProviderId(String value) {

  public ProviderId {
    Objects.requireNonNull(value, "value");
    if (value.isBlank()) {
      throw new IllegalArgumentException("provider id must not be blank");
    }
  }
}
