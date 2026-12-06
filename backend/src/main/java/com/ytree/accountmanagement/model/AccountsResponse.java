package com.ytree.accountmanagement.model;

import com.ytree.accountmanagement.domain.AccountsOverview;
import com.ytree.accountmanagement.domain.AccountsOverview.AccountOverview;
import com.ytree.accountmanagement.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * What every accounts endpoint answers with, so the screen always shows the server's view.
 *
 * @param submittedAt null until the client has submitted
 */
public record AccountsResponse(
    @Schema(nullable = true) Instant submittedAt, List<AccountResponse> accounts) {

  /**
   * @param statement null when the account has no statement yet
   */
  public record AccountResponse(
      UUID id,
      ProviderResponse provider,
      Status status,
      @Schema(description = "null when the account has no statement yet")
          StatementResponse statement) {

    static AccountResponse from(AccountOverview account) {
      return new AccountResponse(
          account.id(),
          ProviderResponse.from(account.provider()),
          account.status(),
          account.statement() == null ? null : StatementResponse.from(account.statement()));
    }
  }

  public static AccountsResponse from(AccountsOverview overview) {
    return new AccountsResponse(
        overview.submission() == null ? null : overview.submission().submittedAt(),
        overview.accounts().stream().map(AccountResponse::from).toList());
  }
}
