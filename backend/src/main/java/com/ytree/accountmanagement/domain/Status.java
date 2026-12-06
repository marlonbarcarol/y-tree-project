package com.ytree.accountmanagement.domain;

/** How an Account stands against the statement requirement. Always derived, never stored. */
public enum Status {
  /** No statement. */
  MISSING,
  /** A statement dated no more than 3 calendar months ago. */
  UPLOADED,
  /** A statement dated more than 3 calendar months ago, so it does not count. */
  OUTDATED
}
