package com.postilon;

import java.util.Map;

/**
 * Rules that forward received email
 * (<a href="https://postilon.com/docs/inbound#forwarding">https://postilon.com/docs/inbound#forwarding</a>).
 * Changing them needs a live key.
 */
public final class ForwardingRules extends Resource {
  ForwardingRules(Postilon client) {
    super(client);
  }

  /**
   * {@code recipient} (an address on an inbound domain, or {@code *@reply.acme.com} for every
   * address there), {@code forward_to} (an address or up to 5), {@code from_contains} and
   * {@code subject_contains} (only emails whose sender or subject contains the text) and
   * {@code enabled} (default {@code true}).
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/forwarding-rules", params);
  }

  /** Every rule, in one list. */
  public JsonObject list() {
    return fetch("/v1/forwarding-rules", null);
  }

  public JsonObject get(String ruleId) {
    return fetch("/v1/forwarding-rules/" + id(ruleId), null);
  }

  /**
   * Changes {@code from_contains}, {@code subject_contains}, {@code forward_to} or {@code enabled}.
   */
  public JsonObject update(String ruleId, Map<String, ?> params) {
    return call("PATCH", "/v1/forwarding-rules/" + id(ruleId), params);
  }

  public JsonObject delete(String ruleId) {
    return call("DELETE", "/v1/forwarding-rules/" + id(ruleId), null);
  }
}
