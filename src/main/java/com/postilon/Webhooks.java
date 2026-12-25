package com.postilon;

import java.util.Map;

/** Endpoints that events are sent to, and their deliveries. */
public final class Webhooks extends Resource {
  Webhooks(Postilon client) {
    super(client);
  }

  /** The response's {@code signing_secret} is the key for {@code verifySignature}. */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/webhooks", params);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/webhooks", null);
  }

  /** Takes {@code limit} and {@code offset}. */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/webhooks", params);
  }

  public JsonObject get(String webhookId) {
    return fetch("/v1/webhooks/" + id(webhookId), null);
  }

  public JsonObject update(String webhookId, Map<String, ?> params) {
    return call("PATCH", "/v1/webhooks/" + id(webhookId), params);
  }

  public JsonObject delete(String webhookId) {
    return call("DELETE", "/v1/webhooks/" + id(webhookId), null);
  }

  /** Sends a {@code webhook.test} event to the endpoint. */
  public JsonObject test(String webhookId) {
    return call("POST", "/v1/webhooks/" + id(webhookId) + "/test", null);
  }

  /** {@code GET /v1/webhooks/events}: the event types an endpoint can subscribe to. */
  public JsonObject listEventTypes() {
    return fetch("/v1/webhooks/events", null);
  }

  /** Like {@link #listDeliveries(Map)}, with the defaults. */
  public JsonObject listDeliveries() {
    return fetch("/v1/webhooks/deliveries", null);
  }

  /**
   * Recent deliveries, optionally of one endpoint ({@code webhook_id}) or with one {@code status}.
   * Takes {@code webhook_id}, {@code status} ({@code pending}, {@code delivered} or {@code failed}),
   * {@code limit} and {@code offset}.
   */
  public JsonObject listDeliveries(Map<String, ?> params) {
    return fetch("/v1/webhooks/deliveries", params);
  }

  /**
   * Queues the endpoint's failed deliveries again, the oldest first and at most 10,000 in one call;
   * {@code queued} in the answer says how many. Test events stay failed.
   */
  public JsonObject replayFailed(String webhookId) {
    return call("POST", "/v1/webhooks/" + id(webhookId) + "/replay-failed", null);
  }

  /** Like {@link #rotateSecret(String, Map)}; the old secret signs too for 24 hours. */
  public JsonObject rotateSecret(String webhookId) {
    return rotateSecret(webhookId, null);
  }

  /**
   * Gives the endpoint a new {@code signing_secret}. The old one signs too for {@code keep_old_hours}
   * (0 to 24), so you can put the new one in place without refusing a request.
   */
  public JsonObject rotateSecret(String webhookId, Map<String, ?> params) {
    return call("POST", "/v1/webhooks/" + id(webhookId) + "/rotate-secret", params);
  }

  /** Sends a delivery again, as a new delivery. */
  public JsonObject replayDelivery(String deliveryId) {
    return call("POST", "/v1/webhooks/deliveries/" + id(deliveryId) + "/replay", null);
  }

  /** Like {@link Webhook#verifySignature(byte[], String, String)}. */
  public boolean verifySignature(byte[] rawBody, String header, String secret) {
    return Webhook.verifySignature(rawBody, header, secret);
  }
}
