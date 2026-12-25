package com.postilon;

import java.util.Map;

/**
 * Marketing email to a segment of contacts
 * (<a href="https://postilon.com/docs/broadcasts">https://postilon.com/docs/broadcasts</a>).
 */
public final class Broadcasts extends Resource {
  Broadcasts(Postilon client) {
    super(client);
  }

  /**
   * Creates a draft: {@code name}, {@code from}, {@code reply_to}, {@code subject},
   * {@code preview_text}, {@code segment_id}, {@code topic_id}, {@code html} and {@code text}. With
   * {@code send} set to {@code true} it is sent, or scheduled at {@code scheduled_at}, too.
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/broadcasts", params);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/broadcasts", null);
  }

  /** Newest first, without content. Takes {@code limit} and {@code offset}. */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/broadcasts", params);
  }

  /** With {@code stats} once sent. */
  public JsonObject get(String broadcastId) {
    return fetch("/v1/broadcasts/" + id(broadcastId), null);
  }

  /** Changes a draft or scheduled broadcast. */
  public JsonObject update(String broadcastId, Map<String, ?> params) {
    return call("PATCH", "/v1/broadcasts/" + id(broadcastId), params);
  }

  /** Deletes a draft, scheduled or canceled broadcast. */
  public JsonObject delete(String broadcastId) {
    return call("DELETE", "/v1/broadcasts/" + id(broadcastId), null);
  }

  /** Like {@link #send(String, Map)}, now. */
  public JsonObject send(String broadcastId) {
    return call("POST", "/v1/broadcasts/" + id(broadcastId) + "/send", null);
  }

  /** Sends now, or with {@code scheduled_at} (RFC 3339, up to 30 days ahead) at that time. */
  public JsonObject send(String broadcastId, Map<String, ?> params) {
    return call("POST", "/v1/broadcasts/" + id(broadcastId) + "/send", params);
  }

  /** Stops a scheduled broadcast, or the queued emails of a sent one. */
  public JsonObject cancel(String broadcastId) {
    return call("POST", "/v1/broadcasts/" + id(broadcastId) + "/cancel", null);
  }

  /** Ends an A/B test early: the version, {@code a} to {@code d}, goes to the rest of the segment now. */
  public JsonObject chooseWinner(String broadcastId, String winner) {
    return call("POST", "/v1/broadcasts/" + id(broadcastId) + "/winner", Map.of("winner", winner));
  }

  /** Copies the broadcast into a new draft. */
  public JsonObject duplicate(String broadcastId) {
    return call("POST", "/v1/broadcasts/" + id(broadcastId) + "/duplicate", null);
  }

  /** Sends a test to up to 5 addresses: {@code "to": ["you@acme.com"]}. */
  public JsonObject test(String broadcastId, Map<String, ?> params) {
    return call("POST", "/v1/broadcasts/" + id(broadcastId) + "/test", params);
  }

  /** Like {@link #listRecipients(String, Map)}, with the defaults. */
  public JsonObject listRecipients(String broadcastId) {
    return fetch("/v1/broadcasts/" + id(broadcastId) + "/recipients", null);
  }

  /**
   * The broadcast's emails and their status. Takes {@code status}, {@code limit} and {@code offset}.
   */
  public JsonObject listRecipients(String broadcastId, Map<String, ?> params) {
    return fetch("/v1/broadcasts/" + id(broadcastId) + "/recipients", params);
  }

  /**
   * {@code GET /v1/broadcasts/{id}/recipients/export.csv}: every email of the broadcast as CSV text,
   * with when it was delivered, first opened and first clicked.
   */
  public String exportRecipientsCsv(String broadcastId) {
    return text(download("/v1/broadcasts/" + id(broadcastId) + "/recipients/export.csv", null));
  }
}
