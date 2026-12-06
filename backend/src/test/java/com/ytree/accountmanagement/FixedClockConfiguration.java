package com.ytree.accountmanagement;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Pins "today" so tests that check dates and statuses never depend on the day they run. */
@TestConfiguration
public class FixedClockConfiguration {

  public static final LocalDate TODAY = LocalDate.of(2026, 12, 5);

  @Bean
  @Primary
  public Clock fixedClock() {
    var noon = TODAY.atTime(12, 0).toInstant(ZoneOffset.UTC);
    return Clock.fixed(noon, ZoneOffset.UTC);
  }
}
