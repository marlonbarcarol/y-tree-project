package com.ytree.accountmanagement.exception;

import com.ytree.accountmanagement.domain.exception.AccountNotFoundException;
import com.ytree.accountmanagement.domain.exception.AlreadySubmittedException;
import com.ytree.accountmanagement.domain.exception.DomainException;
import com.ytree.accountmanagement.domain.exception.NotReadyToSubmitException;
import com.ytree.accountmanagement.domain.exception.ProviderAlreadyHeldException;
import com.ytree.accountmanagement.domain.exception.StatementDatedInFutureException;
import com.ytree.accountmanagement.domain.exception.UnknownProviderException;
import com.ytree.accountmanagement.model.BlockerResponse;
import com.ytree.accountmanagement.model.ValidationError;
import java.util.Comparator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Every error as an RFC 9457 problem detail. Extending {@link ResponseEntityExceptionHandler}
 * covers Spring MVC's own errors (unreadable body, unsupported API version, 405 and others).
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

  /** A domain rule refused the request. The domain's message is written for the client. */
  @ExceptionHandler(DomainException.class)
  public ResponseEntity<ProblemDetail> handleDomainException(DomainException exception) {
    var status = statusFor(exception);
    var problem = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
    if (exception instanceof NotReadyToSubmitException notReady) {
      problem.setTitle("Not ready to submit");
      problem.setProperty(
          "blockers", notReady.blockers().stream().map(BlockerResponse::from).toList());
    }
    LOG.info("Request rejected with {}: {}", status.value(), exception.getMessage());
    return ResponseEntity.status(status).body(problem);
  }

  /**
   * A bug, not a refusal. Logged here, while the request id is still on the log line, and answered
   * with a plain 500 that tells the client nothing about our code.
   */
  @ExceptionHandler(Exception.class)
  public ProblemDetail handleUnexpected(Exception exception) {
    LOG.error("Unexpected error", exception);
    return ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
  }

  /** Sealed, so the compiler checks that every domain exception has a status. */
  private static HttpStatus statusFor(DomainException exception) {
    return switch (exception) {
      case AccountNotFoundException _ -> HttpStatus.NOT_FOUND;
      case UnknownProviderException _, StatementDatedInFutureException _ -> HttpStatus.BAD_REQUEST;
      case ProviderAlreadyHeldException _, AlreadySubmittedException _ -> HttpStatus.CONFLICT;
      case NotReadyToSubmitException _ -> HttpStatus.UNPROCESSABLE_CONTENT;
    };
  }

  /**
   * Spring's standard 400 problem detail, plus an {@code errors} property listing every invalid
   * field, so the client sees everything to fix in one response.
   */
  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    var errors =
        exception.getBindingResult().getFieldErrors().stream()
            .map(error -> new ValidationError(error.getField(), error.getDefaultMessage()))
            // Bean Validation reports in no fixed order, so sort for a stable response.
            .sorted(
                Comparator.comparing(ValidationError::field)
                    .thenComparing(ValidationError::message))
            .toList();
    LOG.info(
        "Request rejected, invalid fields: {}",
        errors.stream().map(ValidationError::field).toList());

    var problem = exception.getBody();
    problem.setProperty("errors", errors);
    return handleExceptionInternal(exception, problem, headers, status, request);
  }
}
