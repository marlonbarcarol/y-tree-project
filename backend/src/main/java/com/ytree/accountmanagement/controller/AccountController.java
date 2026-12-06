package com.ytree.accountmanagement.controller;

import com.ytree.accountmanagement.model.AccountsResponse;
import com.ytree.accountmanagement.model.AddAccountsRequest;
import com.ytree.accountmanagement.model.UploadStatementRequest;
import com.ytree.accountmanagement.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The client's accounts. Every endpoint answers with the whole, updated list. Errors are RFC 9457
 * problem details, see {@link com.ytree.accountmanagement.exception.ApiExceptionHandler}.
 */
@Tag(name = "Accounts")
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

  private final AccountService accountService;

  public AccountController(AccountService accountService) {
    this.accountService = accountService;
  }

  @Operation(summary = "The client's accounts with their statuses, and the submission if made")
  @GetMapping(version = ApiVersions.V1)
  public AccountsResponse list() {
    return AccountsResponse.from(accountService.overview());
  }

  @Operation(
      summary = "Add accounts with providers from the catalogue",
      description = "All or nothing: if any provider is refused, nothing is added.")
  @ApiResponse(responseCode = "200", description = "Added")
  @ApiResponse(responseCode = "400", description = "No providers, or one is not in the catalogue")
  @ApiResponse(
      responseCode = "409",
      description = "A provider is already held, or the client has submitted")
  @PostMapping(version = ApiVersions.V1)
  public AccountsResponse add(@Valid @RequestBody AddAccountsRequest request) {
    return AccountsResponse.from(accountService.addAccounts(request.toProviderIds()));
  }

  @Operation(summary = "Remove an account and its statement")
  @ApiResponse(responseCode = "200", description = "Removed")
  @ApiResponse(responseCode = "400", description = "The id is not a UUID")
  @ApiResponse(responseCode = "404", description = "No such account")
  @ApiResponse(responseCode = "409", description = "Already submitted")
  @DeleteMapping(path = "/{id}", version = ApiVersions.V1)
  public AccountsResponse remove(@PathVariable UUID id) {
    return AccountsResponse.from(accountService.removeAccount(id));
  }

  @Operation(
      summary = "Upload or replace the account's statement",
      description = "An already old statement is accepted and shows as Outdated.")
  @ApiResponse(responseCode = "200", description = "Uploaded")
  @ApiResponse(
      responseCode = "400",
      description =
          "A field is missing, the statement is dated in the future, or the id is not a UUID")
  @ApiResponse(responseCode = "404", description = "No such account")
  @ApiResponse(responseCode = "409", description = "Already submitted")
  @PutMapping(path = "/{id}/statement", version = ApiVersions.V1)
  public AccountsResponse uploadStatement(
      @PathVariable UUID id, @Valid @RequestBody UploadStatementRequest request) {
    return AccountsResponse.from(accountService.uploadStatement(id, request.toStatement()));
  }

  @Operation(
      summary = "Submit the accounts and statements",
      description = "Allowed only when every account is Uploaded. The statuses are then frozen.")
  @ApiResponse(responseCode = "200", description = "Submitted")
  @ApiResponse(responseCode = "409", description = "Already submitted")
  @ApiResponse(
      responseCode = "422",
      description = "No accounts, or some Missing or Outdated, listed in blockers")
  @PostMapping(path = "/submit", version = ApiVersions.V1)
  public AccountsResponse submit() {
    return AccountsResponse.from(accountService.submit());
  }
}
