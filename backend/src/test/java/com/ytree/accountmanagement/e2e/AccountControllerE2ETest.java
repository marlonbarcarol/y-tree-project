package com.ytree.accountmanagement.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.ytree.accountmanagement.TestcontainersConfiguration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

/**
 * The accounts API over real HTTP on a random port, with the real clock and a real PostgreSQL run
 * by Testcontainers. Each test starts from the database as the migrations leave it, with the demo
 * client, and reads the accounts back to show what was stored. The other cases are covered by
 * {@code AccountControllerIT}.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "spring.flyway.clean-disabled=false")
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class AccountControllerE2ETest {

  @Autowired private RestTestClient http;
  @Autowired private Flyway flyway;

  /**
   * Back to the database as the migrations leave it, with the demo client. Cleaning is allowed only
   * here, by the property above.
   */
  @BeforeEach
  void startFromTheSeed() {
    flyway.clean();
    flyway.migrate();
  }

  @Nested
  class ListAccounts {

    @Test
    void whenListedThenTheSeededAccountsWithTheirStatuses() {
      send(HttpMethod.GET, "/api/accounts", null)
          .expectStatus()
          .isOk()
          .expectBody()
          .jsonPath("$.submittedAt")
          .doesNotExist()
          .jsonPath("$.accounts[*].provider.id")
          .isEqualTo(List.of("barclays", "hsbc", "vanguard", "fidelity"))
          .jsonPath("$.accounts[*].status")
          .isEqualTo(List.of("UPLOADED", "MISSING", "OUTDATED", "UPLOADED"))
          .jsonPath("$.accounts[0].statement.statementDate")
          .isEqualTo(today().minusMonths(1).toString());
    }
  }

  @Nested
  class AddAccounts {

    @Test
    void whenProvidersAreAddedThenTheyAreAnsweredAndStoredLastAndMissing() {
      send(HttpMethod.POST, "/api/accounts", "{\"providerIds\": [\"monzo\", \"aviva\"]}")
          .expectStatus()
          .isOk()
          .expectBody()
          .jsonPath("$.accounts[*].provider.id")
          .isEqualTo(List.of("barclays", "hsbc", "vanguard", "fidelity", "monzo", "aviva"));

      var stored = listAccounts();
      assertThat(JsonPath.<List<String>>read(stored, "$.accounts[*].provider.id"))
          .containsExactly("barclays", "hsbc", "vanguard", "fidelity", "monzo", "aviva");
      assertThat(JsonPath.<List<String>>read(stored, "$.accounts[4:].status"))
          .containsExactly("MISSING", "MISSING");
    }

    @Test
    void whenAProviderIsAlreadyHeldThenConflictAndNothingIsStored() {
      send(HttpMethod.POST, "/api/accounts", "{\"providerIds\": [\"monzo\", \"hsbc\"]}")
          .expectStatus()
          .isEqualTo(HttpStatus.CONFLICT);

      assertThat(JsonPath.<Integer>read(listAccounts(), "$.accounts.length()")).isEqualTo(4);
    }
  }

  @Nested
  class RemoveAccount {

    @Test
    void whenAnAccountIsRemovedThenItIsGoneFromTheAnswerAndTheStoredList() {
      send(HttpMethod.DELETE, "/api/accounts/" + accountId("hsbc"), null)
          .expectStatus()
          .isOk()
          .expectBody()
          .jsonPath("$.accounts[*].provider.id")
          .isEqualTo(List.of("barclays", "vanguard", "fidelity"));

      assertThat(JsonPath.<List<String>>read(listAccounts(), "$.accounts[*].provider.id"))
          .containsExactly("barclays", "vanguard", "fidelity");
    }

    @Test
    void whenTheAccountDoesNotExistThenNotFound() {
      send(HttpMethod.DELETE, "/api/accounts/00000000-0000-0000-0000-000000000000", null)
          .expectStatus()
          .isNotFound()
          .expectHeader()
          .contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }
  }

  @Nested
  class UploadStatement {

    @Test
    void whenAStatementDatedTodayIsUploadedThenItIsAnsweredAndStoredAsUploaded() {
      uploadStatement(accountId("hsbc"), today())
          .expectStatus()
          .isOk()
          .expectBody()
          .jsonPath("$.accounts[1].status")
          .isEqualTo("UPLOADED")
          .jsonPath("$.accounts[1].statement.fileName")
          .isEqualTo("new.pdf");

      var stored = listAccounts();
      assertThat(JsonPath.<String>read(stored, "$.accounts[1].status")).isEqualTo("UPLOADED");
      assertThat(JsonPath.<String>read(stored, "$.accounts[1].statement.fileName"))
          .isEqualTo("new.pdf");
      assertThat(JsonPath.<String>read(stored, "$.accounts[1].statement.statementDate"))
          .isEqualTo(today().toString());
    }

    @Test
    void whenTheStatementIsMoreThanThreeMonthsOldThenItIsStoredButOutdated() {
      uploadStatement(accountId("hsbc"), today().minusMonths(3).minusDays(1)).expectStatus().isOk();

      assertThat(JsonPath.<String>read(listAccounts(), "$.accounts[1].status"))
          .isEqualTo("OUTDATED");
    }

    @Test
    void whenTheStatementIsDatedTomorrowThenBadRequestAndNothingIsStored() {
      uploadStatement(accountId("hsbc"), today().plusDays(1)).expectStatus().isBadRequest();

      assertThat(JsonPath.<String>read(listAccounts(), "$.accounts[1].status"))
          .isEqualTo("MISSING");
    }
  }

  @Nested
  class Submit {

    @Test
    void whenThereAreBlockersThenUnprocessableContentAndNothingIsSubmitted() {
      send(HttpMethod.POST, "/api/accounts/submit", null)
          .expectStatus()
          .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT)
          .expectHeader()
          .contentType(MediaType.APPLICATION_PROBLEM_JSON)
          .expectBody()
          .jsonPath("$.blockers[*].reason")
          .isEqualTo(List.of("MISSING", "OUTDATED"));

      assertThat(JsonPath.<String>read(listAccounts(), "$.submittedAt")).isNull();
    }

    @Test
    void whenEveryStatementIsCurrentThenTheSubmissionIsStoredAndNothingCanChange() {
      uploadStatement(accountId("hsbc"), today()).expectStatus().isOk();
      uploadStatement(accountId("vanguard"), today()).expectStatus().isOk();

      var submitted =
          body(send(HttpMethod.POST, "/api/accounts/submit", null).expectStatus().isOk());

      String submittedAt = JsonPath.read(submitted, "$.submittedAt");
      assertThat(submittedAt).isNotBlank();
      assertThat(JsonPath.<String>read(listAccounts(), "$.submittedAt")).isEqualTo(submittedAt);
      uploadStatement(accountId("barclays"), today()).expectStatus().isEqualTo(HttpStatus.CONFLICT);
      send(HttpMethod.DELETE, "/api/accounts/" + accountId("barclays"), null)
          .expectStatus()
          .isEqualTo(HttpStatus.CONFLICT);
      send(HttpMethod.POST, "/api/accounts", "{\"providerIds\": [\"monzo\"]}")
          .expectStatus()
          .isEqualTo(HttpStatus.CONFLICT);
    }
  }

  private static LocalDate today() {
    return LocalDate.now(ZoneOffset.UTC);
  }

  private String listAccounts() {
    return body(send(HttpMethod.GET, "/api/accounts", null).expectStatus().isOk());
  }

  private String accountId(String providerId) {
    return JsonPath.<List<String>>read(
            listAccounts(), "$.accounts[?(@.provider.id == '" + providerId + "')].id")
        .getFirst();
  }

  private ResponseSpec uploadStatement(String accountId, LocalDate statementDate) {
    return send(
        HttpMethod.PUT,
        "/api/accounts/" + accountId + "/statement",
        "{\"fileName\": \"new.pdf\", \"statementDate\": \"" + statementDate + "\"}");
  }

  private ResponseSpec send(HttpMethod method, String path, String json) {
    var request =
        http.method(method)
            .uri(path)
            .header("API-Version", "1")
            .contentType(MediaType.APPLICATION_JSON);
    return (json == null ? request : request.body(json)).exchange();
  }

  private static String body(ResponseSpec response) {
    return response.expectBody(String.class).returnResult().getResponseBody();
  }
}
