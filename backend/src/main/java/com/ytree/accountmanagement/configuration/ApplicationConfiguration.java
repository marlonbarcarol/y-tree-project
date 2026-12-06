package com.ytree.accountmanagement.configuration;

import java.time.Clock;
import java.time.ZoneOffset;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationConfiguration {

  /**
   * The current time for business rules, such as whether a statement is too old. Everything is in
   * UTC, including which calendar day "today" is. It ticks in milliseconds, which the database
   * stores exactly, so a submission time reads back the same as it was answered. Tests replace it.
   */
  @Bean
  public Clock clock() {
    return Clock.tickMillis(ZoneOffset.UTC);
  }
}
