package com.ytree.accountmanagement.model;

import com.ytree.accountmanagement.domain.ProviderId;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.List;

/**
 * @param providerIds catalogue ids, such as {@code legal-and-general}. Anything else is refused
 *     before it reaches the domain, so an id written into a log or a message cannot forge a line.
 */
public record AddAccountsRequest(
    @NotEmpty List<@Pattern(regexp = "[a-z0-9-]{1,64}") String> providerIds) {

  public List<ProviderId> toProviderIds() {
    return providerIds.stream().map(ProviderId::new).toList();
  }
}
