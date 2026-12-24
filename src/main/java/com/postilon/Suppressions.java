package com.postilon;

import java.util.Map;

/** Addresses that are not sent to, such as after a bounce. */
public final class Suppressions extends Resource {
  Suppressions(Postilon client) {
    super(client);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/suppressions", null);
  }

  /** Takes {@code limit} and {@code offset}. */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/suppressions", params);
  }

  /**
   * {@code email_address}, with optional {@code reason} (default {@code manual}) and {@code stream}
   * (left out: every stream).
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/suppressions", params);
  }

  /** Removes a suppression ({@code sup_…}), so the address can be sent to again. */
  public JsonObject delete(String suppressionId) {
    return call("DELETE", "/v1/suppressions/" + id(suppressionId), null);
  }
}
