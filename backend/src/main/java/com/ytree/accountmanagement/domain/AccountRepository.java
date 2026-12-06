package com.ytree.accountmanagement.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * Where the Accounts are kept. Spring Data JPA implements it. There is one client, so every account
 * is theirs.
 */
public interface AccountRepository extends Repository<Account, UUID> {

  Optional<Account> findById(UUID id);

  Account save(Account account);

  void delete(Account account);

  /** Every account as the list shows it, in the order they were added. */
  @Query(
      """
      select new com.ytree.accountmanagement.domain.AccountSummary(
          account.id, account.provider, account.statement)
      from Account account
      order by account.position
      """)
  List<AccountSummary> summaries();

  /** Which of these providers the client already has an account with. */
  @Query(
      """
      select account.provider
      from Account account
      where account.provider in :providers
      order by account.position
      """)
  List<Provider> providersHeldAmong(List<Provider> providers);
}
