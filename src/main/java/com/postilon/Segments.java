package com.postilon;

import java.util.Map;

/**
 * Groups of contacts that broadcasts go to
 * (<a href="https://postilon.com/docs/audience#segments">https://postilon.com/docs/audience#segments</a>).
 */
public final class Segments extends Resource {
  Segments(Postilon client) {
    super(client);
  }

  /**
   * {@code name}, and {@code conditions} for a dynamic segment, which holds the contacts that meet
   * them:
   * {@code { "type": "rule", "field": "contact.properties.plan", "operator": "eq", "value": "pro" }}.
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/segments", params);
  }

  /** Every segment, with its {@code contact_count}, in one list. */
  public JsonObject list() {
    return fetch("/v1/segments", null);
  }

  public JsonObject get(String segmentId) {
    return fetch("/v1/segments/" + id(segmentId), null);
  }

  /** How many contacts meet {@code conditions} now ({@code contact_count}), without creating a segment. */
  public JsonObject preview(Map<String, ?> conditions) {
    return call("POST", "/v1/segments/preview", new JsonObject().with("conditions", conditions));
  }

  /** Renames the segment, or replaces a dynamic segment's {@code conditions}. */
  public JsonObject update(String segmentId, Map<String, ?> params) {
    return call("PATCH", "/v1/segments/" + id(segmentId), params);
  }

  /** Deletes the segment; its contacts stay. */
  public JsonObject delete(String segmentId) {
    return call("DELETE", "/v1/segments/" + id(segmentId), null);
  }

  /** Like {@link #listContacts(String, Map)}, with the defaults. */
  public JsonObject listContacts(String segmentId) {
    return fetch("/v1/segments/" + id(segmentId) + "/contacts", null);
  }

  /** The segment's contacts, newest first. Takes {@code q}, {@code limit} and {@code offset}. */
  public JsonObject listContacts(String segmentId, Map<String, ?> params) {
    return fetch("/v1/segments/" + id(segmentId) + "/contacts", params);
  }
}
