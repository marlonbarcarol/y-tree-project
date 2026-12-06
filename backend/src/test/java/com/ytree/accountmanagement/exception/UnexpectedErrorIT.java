package com.ytree.accountmanagement.exception;

import static com.ytree.accountmanagement.configuration.RequestLoggingFilter.REQUEST_ID_HEADER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ytree.accountmanagement.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** A bug in our code: the client gets a plain 500, and its stack trace keeps the request id. */
@IntegrationTest
@Import(UnexpectedErrorIT.FailingController.class)
@ExtendWith(OutputCaptureExtension.class)
class UnexpectedErrorIT {

  @Autowired private MockMvc mvc;

  @Test
  void whenTheCodeFailsUnexpectedlyThenAProblemDetailAndALoggedStackTrace(CapturedOutput output)
      throws Exception {
    mvc.perform(get("/test/failure").header(REQUEST_ID_HEADER, "failure-1"))
        .andExpect(status().isInternalServerError())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").doesNotExist());

    assertThat(output)
        .containsPattern("\\[failure-1\\].*Unexpected error")
        .contains("IllegalStateException: internal detail");
  }

  @Test
  void whenSpringRefusesARequestThenItsOwnStatusIsKept() throws Exception {
    mvc.perform(get("/no/such/path")).andExpect(status().isNotFound());
    mvc.perform(delete("/api/accounts")).andExpect(status().isMethodNotAllowed());
  }

  @TestConfiguration
  @RestController
  static class FailingController {

    @GetMapping("/test/failure")
    String fail() {
      throw new IllegalStateException("internal detail");
    }
  }
}
