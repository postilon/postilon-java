package com.postilon;

import java.util.Map;

/** API keys of the workspace. A key cannot create one that may do more than itself. */
public final class ApiKeys extends Resource {
  ApiKeys(Postilon client) {
    super(client);
  }

  /**
   * {@code POST /v1/api-keys}: {@code name}, and optionally {@code scope} ({@code full_access},
   * {@code sending_access}, or {@code custom} with {@code permissions} such as
   * {@code { "emails": "write", "domains": "read" }}), {@code environment} ({@code live} or
   * {@code test}), {@code expires_in_days}, {@code domain_id} and {@code stream}. Returns
   * {@code api_key} and {@code token}, the key itself, shown only this once.
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/api-keys", params);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/api-keys", null);
  }

  /** Keys without their secret. Takes {@code limit} and {@code offset}. */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/api-keys", params);
  }

  /** Stops the key until it is resumed. */
  public JsonObject pause(String apiKeyId) {
    return call("POST", "/v1/api-keys/" + id(apiKeyId) + "/pause", null);
  }

  /** Lets a paused key work again. A restricted key cannot resume one that may do more. */
  public JsonObject resume(String apiKeyId) {
    return call("POST", "/v1/api-keys/" + id(apiKeyId) + "/resume", null);
  }

  /** Stops the key at once, for good; it stays listed as {@code revoked}. */
  public JsonObject revoke(String apiKeyId) {
    return call("POST", "/v1/api-keys/" + id(apiKeyId) + "/revoke", null);
  }

  public JsonObject delete(String apiKeyId) {
    return call("DELETE", "/v1/api-keys/" + id(apiKeyId), null);
  }
}
