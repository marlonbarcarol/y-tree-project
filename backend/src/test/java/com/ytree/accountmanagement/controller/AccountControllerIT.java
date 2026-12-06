package com.ytree.accountmanagement.controller;

import static com.ytree.accountmanagement.FixedClockConfiguration.TODAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ytree.accountmanagement.FixedClockConfiguration;
import com.ytree.accountmanagement.IntegrationTest;
import com.ytree.accountmanagement.TestData;
import com.ytree.accountmanagement.domain.Account;
import com.ytree.accountmanagement.domain.AccountRepository;
import com.ytree.accountmanagement.domain.Client;
import com.ytree.accountmanagement.domain.ClientRepository;
import com.ytree.accountmanagement.domain.ProviderRepository;
import com.ytree.accountmanagement.domain.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * The accounts API over MockMvc through the whole app, with the repositories mocked and a fixed
 * date. Each test starts with the demo client's four accounts stubbed, and HSBC's account found by
 * its id. Checks the JSON contract, what each request asks of the repositories, and how each domain
 * error is answered. What ends up stored is for {@code AccountControllerE2ETest}.
 */
@IntegrationTest
@Import(FixedClockConfiguration.class)
class AccountControllerIT {

  /** Spring's detail for a body that cannot be read as the request type. */
  private static final String UNREADABLE_BODY = "Failed to read request";

  private static final String NO_SUCH_ACCOUNT = "00000000-0000-0000-0000-000000000000";

  @Autowired private MockMvc mvc;
  @Autowired private ClientRepository clientRepository;
  @Autowired private AccountRepository accountRepository;
  @Autowired private ProviderRepository providerRepository;

  private final Client client = new Client();
  private final Account hsbc = Account.open(client, TestData.provider("hsbc"));

  @BeforeEach
  void stubTheDatabase() {
    given(clientRepository.findById(Client.ID)).willReturn(Optional.of(client));
    given(clientRepository.findForUpdateById(Client.ID)).willReturn(Optional.of(client));
    given(accountRepository.summaries()).willReturn(TestData.seededAccounts(TODAY));
    given(accountRepository.findById(TestData.accountId("hsbc"))).willReturn(Optional.of(hsbc));
    given(providerRepository.findAllByIdIn(any()))
        .willAnswer(invocation -> TestData.findProviders(invocation.getArgument(0)));
  }

  @Nested
  class ListAccounts {

    @Test
    void whenListedThenEachAccountHasItsDerivedStatusAndStatement() throws Exception {
      mvc.perform(v1(get("/api/accounts")))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.submittedAt").doesNotExist())
          .andExpect(
              jsonPath("$.accounts[*].provider.name")
                  .value(contains("Barclays", "HSBC", "Vanguard", "Fidelity")))
          .andExpect(
              jsonPath("$.accounts[*].status")
                  .value(contains("UPLOADED", "MISSING", "OUTDATED", "UPLOADED")))
          .andExpect(jsonPath("$.accounts[0].id").value(id("barclays")))
          .andExpect(jsonPath("$.accounts[0].statement.fileName").value("barclays_statement.pdf"))
          .andExpect(jsonPath("$.accounts[0].statement.statementDate").value("2026-11-05"))
          .andExpect(jsonPath("$.accounts[1].statement").doesNotExist());
    }

    @Test
    void whenTheHeaderIsMissingThenVersionOneAnswers() throws Exception {
      mvc.perform(get("/api/accounts")).andExpect(status().isOk());
    }

    @Test
    void whenTheApiVersionIsNotSupportedThenBadRequest() throws Exception {
      mvc.perform(get("/api/accounts").header("API-Version", "2"))
          .andExpect(status().isBadRequest());
    }
  }

  @Nested
  class AddAccounts {

    @Test
    void whenProvidersAreAddedThenAnAccountIsSavedForEachAndTheListAnswered() throws Exception {
      mvc.perform(addAccounts("{\"providerIds\": [\"monzo\", \"aj-bell\"]}"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.accounts.length()").value(4));

      var saved = ArgumentCaptor.forClass(Account.class);
      then(accountRepository).should(times(2)).save(saved.capture());
      assertThat(saved.getAllValues())
          .extracting(account -> account.provider().name())
          .containsExactly("Monzo", "AJ Bell");
    }

    @Test
    void whenAProviderIsAlreadyHeldThenConflictAndNothingIsAdded() throws Exception {
      given(accountRepository.providersHeldAmong(any()))
          .willReturn(List.of(TestData.provider("hsbc")));

      mvc.perform(addAccounts("{\"providerIds\": [\"monzo\", \"hsbc\"]}"))
          .andExpect(status().isConflict())
          .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
          .andExpect(jsonPath("$.detail").value("You already added HSBC. Nothing was added."));

      then(accountRepository).should(never()).save(any());
    }

    @Test
    void whenAProviderIsUnknownThenBadRequestAndNothingIsAdded() throws Exception {
      mvc.perform(addAccounts("{\"providerIds\": [\"monzo\", \"no-such-bank\"]}"))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.detail").value("Unknown provider: no-such-bank."));

      then(accountRepository).should(never()).save(any());
    }

    @Test
    void whenNoProviderIsGivenThenBadRequestNamingTheField() throws Exception {
      mvc.perform(addAccounts("{\"providerIds\": []}"))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.errors[0].field").value("providerIds"));
    }

    @Test
    void whenAProviderIdIsNotAStringThenBadRequest() throws Exception {
      mvc.perform(addAccounts("{\"providerIds\": [1]}"))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.detail").value(UNREADABLE_BODY));
    }
  }

  @Nested
  class RemoveAccount {

    @Test
    void whenAnAccountIsRemovedThenItIsDeletedAndTheListAnswered() throws Exception {
      mvc.perform(v1(delete("/api/accounts/{id}", id("hsbc"))))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.accounts.length()").value(4));

      then(accountRepository).should().delete(hsbc);
    }

    @Test
    void whenTheAccountDoesNotExistThenNotFound() throws Exception {
      mvc.perform(v1(delete("/api/accounts/{id}", NO_SUCH_ACCOUNT)))
          .andExpect(status().isNotFound())
          .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
          .andExpect(
              jsonPath("$.detail")
                  .value("This account no longer exists. It may have been removed."));

      then(accountRepository).should(never()).delete(any());
    }

    @Test
    void whenTheIdIsNotAUuidThenBadRequest() throws Exception {
      mvc.perform(v1(delete("/api/accounts/{id}", "not-a-uuid")))
          .andExpect(status().isBadRequest());
    }
  }

  @Nested
  class UploadStatement {

    @Test
    void whenAStatementIsUploadedThenTheAccountHoldsItAndTheListIsAnswered() throws Exception {
      mvc.perform(uploadStatement(id("hsbc"), "2026-12-01"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.accounts.length()").value(4));

      assertThat(hsbc.statement()).isEqualTo(new Statement("new.pdf", LocalDate.of(2026, 12, 1)));
    }

    @Test
    void whenTheStatementIsMoreThanThreeMonthsOldThenItIsStillAccepted() throws Exception {
      mvc.perform(uploadStatement(id("hsbc"), "2026-09-04")).andExpect(status().isOk());

      assertThat(hsbc.statement()).isEqualTo(new Statement("new.pdf", LocalDate.of(2026, 9, 4)));
    }

    @Test
    void whenTheStatementIsDatedInTheFutureThenBadRequestAndItIsNotKept() throws Exception {
      mvc.perform(uploadStatement(id("hsbc"), "2026-12-06"))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.detail").value("The statement date cannot be in the future."));

      assertThat(hsbc.statement()).isNull();
    }

    @Test
    void whenTheRequestIsInvalidThenBadRequestListingEveryInvalidField() throws Exception {
      mvc.perform(uploadStatement(id("hsbc")).content("{\"fileName\": \"\"}"))
          .andExpect(status().isBadRequest())
          .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
          .andExpect(jsonPath("$.errors[*].field").value(contains("fileName", "statementDate")));
    }

    /** A value of the wrong JSON type is refused, not silently converted. */
    @ParameterizedTest
    @ValueSource(
        strings = {
          "{\"fileName\": 123, \"statementDate\": \"2026-11-05\"}",
          "{\"fileName\": true, \"statementDate\": \"2026-11-05\"}",
          "{\"fileName\": 1.5, \"statementDate\": \"2026-11-05\"}",
          "{\"fileName\": \"a.pdf\", \"statementDate\": 20000}"
        })
    void whenAFieldHasTheWrongTypeThenBadRequest(String json) throws Exception {
      mvc.perform(uploadStatement(id("hsbc")).content(json))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.detail").value(UNREADABLE_BODY));
    }

    @Test
    void whenTheAccountDoesNotExistThenNotFound() throws Exception {
      mvc.perform(uploadStatement(NO_SUCH_ACCOUNT, "2026-12-01")).andExpect(status().isNotFound());
    }
  }

  @Nested
  class Submit {

    @Test
    void whenThereAreBlockersThenUnprocessableContentListingEachOne() throws Exception {
      mvc.perform(v1(post("/api/accounts/submit")))
          .andExpect(status().isUnprocessableContent())
          .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
          .andExpect(jsonPath("$.title").value("Not ready to submit"))
          .andExpect(jsonPath("$.blockers[*].reason").value(contains("MISSING", "OUTDATED")))
          .andExpect(
              jsonPath("$.blockers[*].accountId").value(contains(id("hsbc"), id("vanguard"))))
          .andExpect(
              jsonPath("$.blockers[*].message")
                  .value(
                      contains(
                          "HSBC has no statement.",
                          "Vanguard's statement is more than 3 months old.")));
    }

    @Test
    void whenEveryStatementIsCurrentThenSubmittedAndAfterwardsNothingCanChange() throws Exception {
      var current = new Statement("current.pdf", TODAY);
      given(accountRepository.summaries())
          .willReturn(
              List.of(TestData.account("barclays", current), TestData.account("hsbc", current)));

      mvc.perform(v1(post("/api/accounts/submit")))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.submittedAt").value("2026-12-05T12:00:00Z"))
          .andExpect(jsonPath("$.accounts[*].status").value(contains("UPLOADED", "UPLOADED")));

      var alreadySubmitted = "Your accounts have already been submitted and can no longer change.";
      mvc.perform(uploadStatement(id("hsbc"), "2026-12-01"))
          .andExpect(status().isConflict())
          .andExpect(jsonPath("$.detail").value(alreadySubmitted));
      mvc.perform(v1(delete("/api/accounts/{id}", id("hsbc")))).andExpect(status().isConflict());
      mvc.perform(addAccounts("{\"providerIds\": [\"monzo\"]}")).andExpect(status().isConflict());
      mvc.perform(v1(post("/api/accounts/submit"))).andExpect(status().isConflict());
      mvc.perform(v1(get("/api/accounts")))
          .andExpect(jsonPath("$.submittedAt").value("2026-12-05T12:00:00Z"));
    }
  }

  private static String id(String providerId) {
    return TestData.accountId(providerId).toString();
  }

  private static MockHttpServletRequestBuilder v1(MockHttpServletRequestBuilder request) {
    return request.header("API-Version", ApiVersions.V1);
  }

  private static MockHttpServletRequestBuilder addAccounts(String json) {
    return v1(post("/api/accounts")).contentType(MediaType.APPLICATION_JSON).content(json);
  }

  private static MockHttpServletRequestBuilder uploadStatement(String accountId) {
    return v1(put("/api/accounts/{id}/statement", accountId))
        .contentType(MediaType.APPLICATION_JSON);
  }

  private static MockHttpServletRequestBuilder uploadStatement(String accountId, String date) {
    return uploadStatement(accountId)
        .content("{\"fileName\": \"new.pdf\", \"statementDate\": \"" + date + "\"}");
  }
}
