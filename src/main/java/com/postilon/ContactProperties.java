package com.postilon;

import java.util.Map;

/**
 * The workspace's own contact fields
 * (<a href="https://postilon.com/docs/audience#properties">https://postilon.com/docs/audience#properties</a>).
 */
public final class ContactProperties extends Resource {
  ContactProperties(Postilon client) {
    super(client);
  }

  /**
   * {@code key} (letters, digits and underscores), {@code type} ({@code string}, {@code number} or
   * {@code boolean}) and an optional {@code fallback_value}.
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/contact-properties", params);
  }

  /** Every property, in one list. */
  public JsonObject list() {
    return fetch("/v1/contact-properties", null);
  }

  public JsonObject get(String propertyId) {
    return fetch("/v1/contact-properties/" + id(propertyId), null);
  }

  /** Changes the {@code fallback_value}. */
  public JsonObject update(String propertyId, Map<String, ?> params) {
    return call("PATCH", "/v1/contact-properties/" + id(propertyId), params);
  }

  /** Deletes the property and every contact's value for it. */
  public JsonObject delete(String propertyId) {
    return call("DELETE", "/v1/contact-properties/" + id(propertyId), null);
  }
}
