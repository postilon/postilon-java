package com.postilon;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A JSON object: a {@link Map} in the order of its fields, for a request's fields and for the API's
 * answers. Values are {@link String}, {@link Boolean}, {@link Long}, {@link Double},
 * {@code JsonObject}, {@link List} or null.
 *
 * <p>In a request, a value can be any {@link Number}, {@link Map} or {@link Iterable} too, an
 * {@link java.time.Instant} (sent as RFC 3339) or a {@code byte[]} (sent in Base64, as for an
 * attachment's {@code content}).
 */
public final class JsonObject extends LinkedHashMap<String, Object> {
  private static final long serialVersionUID = 1L;

  /** Reads a JSON object, such as a webhook's body. Throws {@link IllegalArgumentException} for anything else. */
  public static JsonObject parse(String json) {
    Object value = Json.parse(json);
    if (!(value instanceof JsonObject)) {
      throw new IllegalArgumentException("Not a JSON object");
    }
    return (JsonObject) value;
  }

  /** Sets a field, null too, and returns this object. */
  public JsonObject with(String name, Object value) {
    put(name, value);
    return this;
  }

  /** The text of a field, or null. */
  public String getString(String name) {
    return (String) get(name);
  }

  /** The whole number of a field; 0 when it is null or missing. */
  public long getLong(String name) {
    Number value = (Number) get(name);
    return value == null ? 0 : value.longValue();
  }

  /** Whether a field is {@code true}. */
  public boolean getBoolean(String name) {
    return Boolean.TRUE.equals(get(name));
  }

  /** The object in a field, or null. */
  public JsonObject getObject(String name) {
    return (JsonObject) get(name);
  }

  /** The objects in a field, such as {@code data} of a list; empty when it is null or missing. */
  @SuppressWarnings("unchecked")
  public List<JsonObject> getObjects(String name) {
    Object value = get(name);
    return value == null ? List.of() : (List<JsonObject>) value;
  }

  /** The object as JSON. */
  @Override
  public String toString() {
    return Json.write(this);
  }
}
