package com.ytree.accountmanagement.configuration;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ytree.accountmanagement.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** The generated API documentation, which springdoc builds from the running app. */
@IntegrationTest
class OpenApiConfigurationIT {

  private static final String PROBLEM = "#/components/schemas/Problem";

  @Autowired private MockMvc mvc;

  @Test
  void whenErrorsAreDocumentedThenEveryOneHasTheProblemDetailBody() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.paths.*.*.responses['400','404','409','422'].content.*.schema.$ref")
                .value(everyItem(is(PROBLEM))))
        // everyItem passes on an empty list, so check one response by name too.
        .andExpect(
            jsonPath(
                    "$.paths['/api/accounts/submit'].post.responses['422']"
                        + ".content['application/problem+json'].schema.$ref")
                .value(PROBLEM))
        .andExpect(
            jsonPath(
                    "$.paths['/api/accounts/submit'].post.responses['200']"
                        + ".content['application/json'].schema.$ref")
                .value("#/components/schemas/AccountsResponse"));
  }
}
