package com.ytree.accountmanagement.model;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.util.List;

/**
 * The body of every error, as the API documentation shows it. The handler builds it as a Spring
 * {@code ProblemDetail}, see {@link com.ytree.accountmanagement.exception.ApiExceptionHandler}.
 */
@Schema(name = "Problem", description = "An RFC 9457 problem detail")
public record ProblemResponse(
    @Schema(requiredMode = RequiredMode.REQUIRED) String title,
    @Schema(requiredMode = RequiredMode.REQUIRED) int status,
    @Schema(
            requiredMode = RequiredMode.REQUIRED,
            description = "Written for the client, ready to show")
        String detail,
    @Schema(description = "Only on a 400 for invalid fields") List<ValidationError> errors,
    @Schema(description = "Only on a 422 from submit") List<BlockerResponse> blockers) {}
