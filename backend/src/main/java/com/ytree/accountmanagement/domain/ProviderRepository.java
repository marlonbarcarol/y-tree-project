package com.ytree.accountmanagement.domain;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * The fixed catalogue of Providers a client can pick from. A Flyway migration fills it, and Spring
 * Data JPA implements this interface.
 */
public interface ProviderRepository extends Repository<Provider, String> {

  /** In alphabetical order of name, ignoring case, so HSBC comes after Hargreaves Lansdown. */
  @Query("select provider from Provider provider order by lower(provider.name)")
  List<Provider> findAllOrderedByName();

  /** The providers with these ids, in one query. An id not in the catalogue finds nothing. */
  List<Provider> findAllByIdIn(Collection<String> ids);
}
