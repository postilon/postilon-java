package com.postilon;

import java.util.Map;

/**
 * Email received on an inbound domain
 * (<a href="https://postilon.com/docs/inbound">https://postilon.com/docs/inbound</a>).
 */
public final class Inbound extends Resource {
  Inbound(Postilon client) {
    super(client);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/inbound", null);
  }

  /**
   * {@code GET /v1/inbound}, newest first; {@code q} searches the subject, sender and recipient.
   * Takes {@code q}, {@code limit} and {@code offset}.
   */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/inbound", params);
  }

  /** {@code GET /v1/inbound/{id}}, with its headers. */
  public JsonObject get(String inboundId) {
    return fetch("/v1/inbound/" + id(inboundId), null);
  }

  /** Attachment {@code index} (from 0, as in {@code attachments}), as a binary string. */
  public byte[] attachment(String inboundId, int index) {
    return download("/v1/inbound/" + id(inboundId) + "/attachments/" + index, null);
  }

  /** The message as received (RFC 5322). */
  public byte[] raw(String inboundId) {
    return download("/v1/inbound/" + id(inboundId) + "/raw", null);
  }

  /** Like {@link #forward(String, Map, String)}, without an idempotency key. */
  public JsonObject forward(String inboundId, Map<String, ?> params) {
    return forward(inboundId, params, null);
  }

  /**
   * {@code POST /v1/inbound/{id}/forward}: sends the email on, with its attachments, to {@code to}
   * (an address or a list); answers go to its sender. {@code from} is an address on a verified
   * domain; by default the address that received the email, under its sender's name. Needs a live
   * key. {@code idempotencyKey} is sent as the {@code Idempotency-Key} header.
   */
  public JsonObject forward(String inboundId, Map<String, ?> params, String idempotencyKey) {
    return call("POST", "/v1/inbound/" + id(inboundId) + "/forward", params, idempotencyKey);
  }
}
