package com.postilon;

import java.util.Map;

/**
 * Sending streams keep kinds of email apart, such as receipts and password resets, each with its
 * own suppressions. {@code transactional} is the default stream and cannot be changed or deleted.
 */
public final class Streams extends Resource {
  Streams(Postilon client) {
    super(client);
  }

  /** Every stream, in one list. */
  public JsonObject list() {
    return fetch("/v1/streams", null);
  }

  /**
   * {@code name} is 1 to 32 lowercase letters, digits or hyphens; {@code description} is optional.
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/streams", params);
  }

  public JsonObject get(String name) {
    return fetch("/v1/streams/" + id(name), null);
  }

  /** Changes the {@code description}. */
  public JsonObject update(String name, Map<String, ?> params) {
    return call("PATCH", "/v1/streams/" + id(name), params);
  }

  /** Fails with {@code 409 stream_in_use} while an active API key sends in the stream. */
  public JsonObject delete(String name) {
    return call("DELETE", "/v1/streams/" + id(name), null);
  }
}
