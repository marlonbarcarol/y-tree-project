package com.ytree.accountmanagement;

import org.springframework.boot.SpringApplication;

/**
 * Runs the app against a fresh PostgreSQL in Docker: {@code ./gradlew bootTestRun}. Used by {@code
 * mise run dev} and the Playwright e2e tests, so each start has the demo client as seeded.
 */
public class TestAccountManagementApplication {

  public static void main(String[] args) {
    SpringApplication.from(AccountManagementApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
