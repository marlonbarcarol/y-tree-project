package com.ytree.accountmanagement;

import com.ytree.accountmanagement.domain.AccountSummary;
import com.ytree.accountmanagement.domain.Provider;
import com.ytree.accountmanagement.domain.ProviderId;
import com.ytree.accountmanagement.domain.Statement;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Providers and the demo client's accounts, for tests that mock the database. The accounts match
 * the seed migration ({@code V3__seed_client.sql}).
 */
public final class TestData {

  /** Part of the catalogue, in its alphabetical order. */
  public static final List<Provider> PROVIDERS =
      List.of(
          new Provider(new ProviderId("aj-bell"), "AJ Bell"),
          new Provider(new ProviderId("barclays"), "Barclays"),
          new Provider(new ProviderId("fidelity"), "Fidelity"),
          new Provider(new ProviderId("hsbc"), "HSBC"),
          new Provider(new ProviderId("monzo"), "Monzo"),
          new Provider(new ProviderId("vanguard"), "Vanguard"));

  private TestData() {}

  /** The providers with these ids, as the catalogue would find them. */
  public static List<Provider> findProviders(Collection<String> ids) {
    return PROVIDERS.stream().filter(provider -> ids.contains(provider.id().value())).toList();
  }

  public static Provider provider(String id) {
    return findProviders(List.of(id)).getFirst();
  }

  /** Barclays and Fidelity Uploaded, HSBC Missing and Vanguard Outdated on {@code today}. */
  public static List<AccountSummary> seededAccounts(LocalDate today) {
    return List.of(
        account("barclays", new Statement("barclays_statement.pdf", today.minusMonths(1))),
        account("hsbc", null),
        account("vanguard", new Statement("old_statement.pdf", today.minusMonths(5))),
        account("fidelity", new Statement("fidelity_q3.pdf", today.minusMonths(2))));
  }

  /** The account with this provider. Its statement may be null. */
  public static AccountSummary account(String providerId, Statement statement) {
    return new AccountSummary(accountId(providerId), provider(providerId), statement);
  }

  /** The id of the account with this provider: always the same one. */
  public static UUID accountId(String providerId) {
    return UUID.nameUUIDFromBytes(providerId.getBytes(StandardCharsets.UTF_8));
  }
}
