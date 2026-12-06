package com.ytree.accountmanagement.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ApplicationConfigurationTest {

  @Test
  void whenTheAppAsksForTheTimeThenTodayIsTheUtcDate() {
    assertThat(new ApplicationConfiguration().clock().getZone()).isEqualTo(ZoneOffset.UTC);
  }
}
