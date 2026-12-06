package com.ytree.accountmanagement.configuration;

import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;

import com.ytree.accountmanagement.model.ProblemResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The API's description for Swagger UI ({@code /swagger-ui.html}) and {@code /v3/api-docs}. */
@Configuration
public class OpenApiConfiguration {

  private static final String DESCRIPTION =
      """
      The client's accounts, their statements and the submission.

      Send the version in the `API-Version` header. Without it, version 1 is used.

      Every change answers with the whole, updated list of accounts. Errors are RFC 9457 problem \
      details with a `detail` to show the client. A 400 for invalid fields lists them in \
      `errors`, and a 422 on submit lists what is in the way in `blockers`. An unsupported \
      version, or a malformed id or parameter, is a 400 on any endpoint.\
      """;

  @Bean
  public OpenAPI openApi() {
    return new OpenAPI()
        .info(new Info().title("Account management API").version("1").description(DESCRIPTION));
  }

  /**
   * Gives every 4xx response the problem detail body. Without it, springdoc documents an error
   * response with the endpoint's success body.
   */
  @Bean
  public OpenApiCustomizer problemDetailResponses() {
    return openApi -> {
      // true: OpenAPI 3.1 schemas, like the ones springdoc generates for the rest of the spec.
      var problem =
          ModelConverters.getInstance(true).readAllAsResolvedSchema(ProblemResponse.class);
      var components = openApi.getComponents();
      problem.referencedSchemas.forEach(components::addSchemas);
      var content =
          new Content()
              .addMediaType(
                  APPLICATION_PROBLEM_JSON_VALUE,
                  new MediaType().schema(new Schema<>().$ref(problem.schema.getName())));

      openApi
          .getPaths()
          .values()
          .forEach(path ->
              path.readOperations()
                  .forEach(operation ->
                      operation
                          .getResponses()
                          .forEach((code, response) -> {
                            if (code.startsWith("4")) {
                              response.setContent(content);
                            }
                          })));
    };
  }
}
