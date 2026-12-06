package com.ytree.accountmanagement.model;

import com.ytree.accountmanagement.domain.Blocker;
import com.ytree.accountmanagement.domain.Blocker.Reason;
import com.ytree.accountmanagement.domain.Statement;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * One reason the client cannot submit, with a message ready to show.
 *
 * @param accountId null for {@link Reason#NO_ACCOUNTS}
 */
public record BlockerResponse(
    Reason reason, @Schema(nullable = true) UUID accountId, String message) {

  public static BlockerResponse from(Blocker blocker) {
    return new BlockerResponse(blocker.reason(), blocker.accountId(), messageFor(blocker));
  }

  private static String messageFor(Blocker blocker) {
    return switch (blocker.reason()) {
      case NO_ACCOUNTS -> "Add at least one provider.";
      case MISSING -> blocker.provider().name() + " has no statement.";
      case OUTDATED ->
          blocker.provider().name()
              + "'s statement is more than "
              + Statement.MAX_AGE.getMonths()
              + " months old.";
    };
  }
}
