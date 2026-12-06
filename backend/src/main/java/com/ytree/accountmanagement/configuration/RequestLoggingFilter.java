package com.ytree.accountmanagement.configuration;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives every request an id and logs one line when it finishes.
 *
 * <ul>
 *   <li>The id is the caller's {@code X-Request-Id} when it is safe to log, otherwise a new UUID.
 *       It is returned in the response, and added to every log line of the request (see
 *       logging.pattern.level), so one request's lines can be found together.
 *   <li>The summary line has the method, path and status, never the body.
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

  public static final String REQUEST_ID_HEADER = "X-Request-Id";
  static final String MDC_KEY = "requestId";

  private static final Logger LOG = LoggerFactory.getLogger(RequestLoggingFilter.class);

  /** Letters, digits and dashes only, so a caller cannot inject fake lines into our logs. */
  private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    var requestId = requestIdFrom(request);
    MDC.put(MDC_KEY, requestId);
    response.setHeader(REQUEST_ID_HEADER, requestId);

    try {
      chain.doFilter(request, response);
    } finally {
      LOG.info("{} {} -> {}", request.getMethod(), request.getRequestURI(), response.getStatus());
      MDC.remove(MDC_KEY);
    }
  }

  /** Health checks would fill the logs with noise. */
  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return request.getRequestURI().startsWith("/actuator");
  }

  private static String requestIdFrom(HttpServletRequest request) {
    var given = request.getHeader(REQUEST_ID_HEADER);
    return given != null && SAFE_ID.matcher(given).matches() ? given : UUID.randomUUID().toString();
  }
}
