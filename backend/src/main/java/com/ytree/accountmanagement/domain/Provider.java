package com.ytree.accountmanagement.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.Objects;

/**
 * An institution a client could hold money with, taken from the catalogue. It has no Status. Two
 * Providers with the same id are the same Provider.
 */
@Entity
public class Provider {

  @Id private String id;
  private String name;

  /** For JPA only. */
  protected Provider() {}

  public Provider(ProviderId id, String name) {
    this.id = Objects.requireNonNull(id, "id").value();
    this.name = Objects.requireNonNull(name, "name");
  }

  public ProviderId id() {
    return new ProviderId(id);
  }

  public String name() {
    return name;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Provider provider && id.equals(provider.id);
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }

  @Override
  public String toString() {
    return name;
  }
}
