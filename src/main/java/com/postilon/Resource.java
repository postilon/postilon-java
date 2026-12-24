package com.postilon;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** What the resources share. */
abstract class Resource {
  final Postilon client;

  Resource(Postilon client) {
    this.client = client;
  }

  JsonObject fetch(String path, Map<String, ?> query) {
    return client.fetch(path, query);
  }

  byte[] download(String path, Map<String, ?> query) {
    return client.download(path, query);
  }

  JsonObject call(String verb, String path, Map<String, ?> body) {
    return client.json(verb, path, body, null);
  }

  JsonObject call(String verb, String path, Map<String, ?> body, String idempotencyKey) {
    return client.json(verb, path, body, idempotencyKey);
  }

  static String text(byte[] bytes) {
    return new String(bytes, StandardCharsets.UTF_8);
  }

  /** An ID, name or address as one segment of a path. Without one, the path would name the whole collection. */
  static String id(String value) {
    if (value == null || value.isEmpty()) {
      throw new IllegalArgumentException("Postilon: an ID is required");
    }
    return Postilon.encode(value).replace("+", "%20");
  }
}
