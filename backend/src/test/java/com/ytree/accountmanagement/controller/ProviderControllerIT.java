package com.ytree.accountmanagement.controller;

import static org.hamcrest.Matchers.contains;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ytree.accountmanagement.IntegrationTest;
import com.ytree.accountmanagement.TestData;
import com.ytree.accountmanagement.domain.ProviderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** The providers API over MockMvc through the whole app, with the repositories mocked. */
@IntegrationTest
class ProviderControllerIT {

  @Autowired private MockMvc mvc;
  @Autowired private ProviderRepository providerRepository;

  @BeforeEach
  void stubTheDatabase() {
    given(providerRepository.findAllOrderedByName()).willReturn(TestData.PROVIDERS);
  }

  @Nested
  class ListProviders {

    @Test
    void whenListedThenEveryProviderComesBackInTheCatalogueOrder() throws Exception {
      mvc.perform(get("/api/providers").header("API-Version", ApiVersions.V1))
          .andExpect(status().isOk())
          .andExpect(
              jsonPath("$[*].id")
                  .value(contains("aj-bell", "barclays", "fidelity", "hsbc", "monzo", "vanguard")))
          .andExpect(jsonPath("$[0].name").value("AJ Bell"))
          .andExpect(jsonPath("$[3].name").value("HSBC"));
    }

    @Test
    void whenTheApiVersionIsNotSupportedThenBadRequest() throws Exception {
      mvc.perform(get("/api/providers").header("API-Version", "2"))
          .andExpect(status().isBadRequest());
    }
  }
}
