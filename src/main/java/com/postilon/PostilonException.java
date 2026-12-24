package com.postilon;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * An error answered by the Postilon API: a code and a message with an HTTP status. The codes are at
 * <a href="https://postilon.com/docs/errors">https://postilon.com/docs/errors</a>.
 */
public final class PostilonException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  private final int status;
  private final String code;
  private final Instant rateLimitReset;

  PostilonException(int status, String code, String message, Instant rateLimitReset) {
    super(message);
    this.status = status;
    this.code = code;
    this.rateLimitReset = rateLimitReset;
  }

  /** The HTTP status, such as 403. */
  public int getStatus() {
    return status;
  }

  /** The error's code, such as {@code domain_not_verified}; {@code http_error} when the answer was not a Postilon error. */
  public String getCode() {
    return code;
  }

  /** For {@code 429 rate_limit_exceeded}: when the rate limit window resets, to try again after. Null otherwise. */
  public Instant getRateLimitReset() {
    return rateLimitReset;
  }

  static PostilonException from(HttpResponse<byte[]> response) {
    int status = response.statusCode();
    String code = "http_error";
    String message = "HTTP " + status;
    try {
      Object error = JsonObject.parse(new String(response.body(), StandardCharsets.UTF_8)).get("error");
      if (error instanceof JsonObject && ((JsonObject) error).get("code") instanceof String) {
        code = ((JsonObject) error).getString("code");
        Object text = ((JsonObject) error).get("message");
        if (text instanceof String && !((String) text).isEmpty()) {
          message = (String) text;
        }
      }
    } catch (IllegalArgumentException e) {
      // Not JSON, such as a proxy's error page.
    }
    Instant reset = null;
    if (status == 429 && code.equals("rate_limit_exceeded")) {
      reset = response.headers().firstValue("X-RateLimit-Reset").filter(value -> value.matches("\\d{1,11}"))
          .map(value -> Instant.ofEpochSecond(Long.parseLong(value))).orElse(null);
    }
    return new PostilonException(status, code, message, reset);
  }
}
