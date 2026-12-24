package com.postilon;

import java.util.Map;

/**
 * Signup forms that add people to the Audience
 * (<a href="https://postilon.com/docs/forms">https://postilon.com/docs/forms</a>).
 */
public final class Forms extends Resource {
  Forms(Postilon client) {
    super(client);
  }

  /**
   * {@code name}, and for example {@code title}, {@code fields} (each with {@code key},
   * {@code label} and {@code required}), {@code segment_ids}, {@code topic_ids}, and
   * {@code confirmation} with the {@code from} of the double opt-in email, which is on unless
   * {@code double_opt_in} is {@code false}.
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/forms", params);
  }

  /** Every form, in one list. */
  public JsonObject list() {
    return fetch("/v1/forms", null);
  }

  public JsonObject get(String formId) {
    return fetch("/v1/forms/" + id(formId), null);
  }

  public JsonObject update(String formId, Map<String, ?> params) {
    return call("PATCH", "/v1/forms/" + id(formId), params);
  }

  /** Deletes the form and its signups; the contacts stay. */
  public JsonObject delete(String formId) {
    return call("DELETE", "/v1/forms/" + id(formId), null);
  }

  /** Like {@link #listSubmissions(String, Map)}, with the defaults. */
  public JsonObject listSubmissions(String formId) {
    return fetch("/v1/forms/" + id(formId) + "/submissions", null);
  }

  /**
   * Who signed up, newest first: one entry per email address. Takes {@code status} ({@code pending}
   * or {@code confirmed}), {@code limit} and {@code offset}.
   */
  public JsonObject listSubmissions(String formId, Map<String, ?> params) {
    return fetch("/v1/forms/" + id(formId) + "/submissions", params);
  }
}
