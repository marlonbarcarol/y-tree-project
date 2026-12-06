package com.ytree.accountmanagement.domain.exception;

import com.ytree.accountmanagement.domain.Blocker;
import java.util.List;

/** The client tried to submit while there are Blockers. */
public final class NotReadyToSubmitException extends DomainException {

  private final List<Blocker> blockers;

  public NotReadyToSubmitException(List<Blocker> blockers) {
    super("Some accounts still need a current statement.");
    this.blockers = List.copyOf(blockers);
  }

  public List<Blocker> blockers() {
    return blockers;
  }
}
