package com.ytree.accountmanagement.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;

/**
 * Where the Client is kept. Spring Data JPA implements it. There is one client, with the id {@link
 * Client#ID}.
 */
public interface ClientRepository extends Repository<Client, Long> {

  Optional<Client> findById(long id);

  /**
   * Locks the client's row until the transaction ends (a row lock, which Hibernate sends as {@code
   * SELECT ... FOR NO KEY UPDATE}). Another change to the client or its accounts waits here, so two
   * changes never interleave. Call it inside a transaction.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<Client> findForUpdateById(long id);
}
