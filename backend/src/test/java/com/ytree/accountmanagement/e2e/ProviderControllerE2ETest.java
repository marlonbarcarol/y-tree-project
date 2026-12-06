package com.ytree.accountmanagement.e2e;

import com.ytree.accountmanagement.TestcontainersConfiguration;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * The providers API over real HTTP on a random port, with the catalogue the migrations put in a
 * real PostgreSQL, run by Testcontainers.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class ProviderControllerE2ETest {

  @Autowired private RestTestClient http;

  @Nested
  class ListProviders {

    @Test
    void whenListedThenTheWholeCatalogueInAlphabeticalOrderIgnoringCase() {
      http.get()
          .uri("/api/providers")
          .header("API-Version", "1")
          .exchange()
          .expectStatus()
          .isOk()
          .expectBody()
          .jsonPath("$[*].name")
          .isEqualTo(
              List.of(
                  "AJ Bell",
                  "Aviva",
                  "Barclays",
                  "Fidelity",
                  "Hargreaves Lansdown",
                  "HSBC",
                  "Legal & General",
                  "Lloyds",
                  "Monzo",
                  "Nationwide",
                  "NatWest",
                  "Santander",
                  "Scottish Widows",
                  "Vanguard"));
    }
  }
}
