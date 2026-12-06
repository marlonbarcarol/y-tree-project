package com.ytree.accountmanagement;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * A PostgreSQL in Docker for the tests and for {@code ./gradlew bootTestRun}. {@code
 * ServiceConnection} points the app's data source at it, and it starts empty every time.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

  /** The same image as compose.yaml. */
  public static final String POSTGRES_IMAGE = "postgres:18.7-alpine";

  @Bean
  @ServiceConnection
  public PostgreSQLContainer postgres() {
    return new PostgreSQLContainer(POSTGRES_IMAGE);
  }
}
