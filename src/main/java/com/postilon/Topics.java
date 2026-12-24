package com.postilon;

import java.util.Map;

/**
 * The kinds of email contacts subscribe to or leave
 * (<a href="https://postilon.com/docs/audience#topics">https://postilon.com/docs/audience#topics</a>).
 */
public final class Topics extends Resource {
  Topics(Postilon client) {
    super(client);
  }

  /**
   * {@code name}, {@code description}, {@code default_subscription} ({@code opt_in} or
   * {@code opt_out}, cannot change later) and {@code visibility} ({@code public} or
   * {@code private}).
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/topics", params);
  }

  /** Every topic, in one list. */
  public JsonObject list() {
    return fetch("/v1/topics", null);
  }

  public JsonObject get(String topicId) {
    return fetch("/v1/topics/" + id(topicId), null);
  }

  public JsonObject update(String topicId, Map<String, ?> params) {
    return call("PATCH", "/v1/topics/" + id(topicId), params);
  }

  public JsonObject delete(String topicId) {
    return call("DELETE", "/v1/topics/" + id(topicId), null);
  }
}
