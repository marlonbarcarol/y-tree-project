package com.ytree.accountmanagement.configuration;

import static com.ytree.accountmanagement.configuration.RequestLoggingFilter.REQUEST_ID_HEADER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ytree.accountmanagement.IntegrationTest;
import com.ytree.accountmanagement.domain.Client;
import com.ytree.accountmanagement.domain.ClientRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Request ids and the one summary line per request, and that a caller cannot forge log lines.
 * Requests remove an unknown account, which is refused with 404 and changes nothing.
 */
@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingFilterIT {

  private static final String UNKNOWN_ACCOUNT = "/api/accounts/" + UUID.randomUUID();

  @Autowired private MockMvc mvc;
  @Autowired private ClientRepository clientRepository;

  @BeforeEach
  void stubTheClient() {
    given(clientRepository.findForUpdateById(Client.ID)).willReturn(Optional.of(new Client()));
  }

  @Test
  void whenNoRequestIdIsSentThenOneIsGenerated() throws Exception {
    var requestId =
        mvc.perform(delete(UNKNOWN_ACCOUNT)).andReturn().getResponse().getHeader(REQUEST_ID_HEADER);

    assertThat(UUID.fromString(requestId)).isNotNull();
  }

  @Test
  void whenASafeRequestIdIsSentThenItIsUsed() throws Exception {
    var requestId =
        mvc.perform(delete(UNKNOWN_ACCOUNT).header(REQUEST_ID_HEADER, "abc-123"))
            .andReturn()
            .getResponse()
            .getHeader(REQUEST_ID_HEADER);

    assertThat(requestId).isEqualTo("abc-123");
  }

  @Test
  void whenAnUnsafeRequestIdIsSentThenItIsReplaced(CapturedOutput output) throws Exception {
    // A line break would let the caller write a fake line into our logs.
    var injected = "abc\n2026-01-01 ERROR fake log line";

    var requestId =
        mvc.perform(delete(UNKNOWN_ACCOUNT).header(REQUEST_ID_HEADER, injected))
            .andReturn()
            .getResponse()
            .getHeader(REQUEST_ID_HEADER);

    assertThat(requestId).isNotEqualTo(injected);
    assertThat(UUID.fromString(requestId)).isNotNull();
    assertThat(output).doesNotContain("fake log line");
  }

  @Test
  void whenARequestFinishesThenOneSummaryLineIsLoggedWithItsRequestId(CapturedOutput output)
      throws Exception {
    mvc.perform(delete(UNKNOWN_ACCOUNT).header(REQUEST_ID_HEADER, "summary-test"));

    assertThat(output)
        .containsPattern("\\[summary-test\\].*DELETE " + UNKNOWN_ACCOUNT + " -> 404")
        .containsPattern("\\[summary-test\\].*Request rejected with 404");
  }

  @Test
  void whenAProviderIdHasALineBreakThenItIsRefusedAndNeverLogged(CapturedOutput output)
      throws Exception {
    mvc.perform(
            post("/api/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"providerIds\": [\"x\\n2026-01-01 ERROR fake log line\"]}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("providerIds[0]"));

    assertThat(output).doesNotContain("fake log line");
  }

  @Test
  void whenTheHealthIsCheckedThenItIsUpAndNotLogged(CapturedOutput output) throws Exception {
    mvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));

    assertThat(output).doesNotContain("/actuator/health ->");
  }
}
