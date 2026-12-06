package com.ytree.accountmanagement.controller;

import com.ytree.accountmanagement.model.ProviderResponse;
import com.ytree.accountmanagement.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The catalogue of Providers. */
@Tag(name = "Providers")
@RestController
@RequestMapping("/api/providers")
public class ProviderController {

  private final AccountService accountService;

  public ProviderController(AccountService accountService) {
    this.accountService = accountService;
  }

  /** Every provider, held or not. The picker hides the ones the client already holds. */
  @Operation(operationId = "listProviders", summary = "The whole catalogue, in alphabetical order")
  @GetMapping(version = ApiVersions.V1)
  public List<ProviderResponse> list() {
    return accountService.providers().stream().map(ProviderResponse::from).toList();
  }
}
