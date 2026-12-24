package com.postilon;

import java.util.Map;

/**
 * Custom events that start automations
 * (<a href="https://postilon.com/docs/automations">https://postilon.com/docs/automations</a>). An
 * event is named by its ID or name.
 */
public final class Events extends Resource {
  Events(Postilon client) {
    super(client);
  }

  /** Like {@link #send(Map, String)}, without an idempotency key. */
  public JsonObject send(Map<String, ?> params) {
    return send(params, null);
  }

  /**
   * {@code POST /v1/events/send}: {@code event}, {@code email} or {@code contact_id}, and
   * {@code payload}; every active automation triggered by the event starts a run.
   * {@code idempotencyKey} is sent as the {@code Idempotency-Key} header: for 24 hours, the same key
   * for the same event and contact starts nothing more.
   */
  public JsonObject send(Map<String, ?> params, String idempotencyKey) {
    return call("POST", "/v1/events/send", params, idempotencyKey);
  }

  /** Adds an event: {@code name}, with an optional {@code schema}. */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/events", params);
  }

  /** Every event, with {@code received_30d} and {@code last_received_at}, in one list. */
  public JsonObject list() {
    return fetch("/v1/events", null);
  }

  public JsonObject get(String event) {
    return fetch("/v1/events/" + id(event), null);
  }

  /** Replaces the event's {@code schema}. */
  public JsonObject update(String event, Map<String, ?> params) {
    return call("PATCH", "/v1/events/" + id(event), params);
  }

  public JsonObject delete(String event) {
    return call("DELETE", "/v1/events/" + id(event), null);
  }
}
