package com.ytree.accountmanagement.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ytree.accountmanagement.domain.Blocker.Reason;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BlockerTest {

  private static final Provider HSBC = new Provider(new ProviderId("hsbc"), "HSBC");

  @Test
  void whenAnAccountBlockerHasNoAccountThenItCannotBeBuilt() {
    assertThatThrownBy(() -> new Blocker(Reason.MISSING, null, null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void whenTheNoAccountsBlockerNamesAnAccountThenItCannotBeBuilt() {
    assertThatThrownBy(() -> new Blocker(Reason.NO_ACCOUNTS, UUID.randomUUID(), HSBC))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
