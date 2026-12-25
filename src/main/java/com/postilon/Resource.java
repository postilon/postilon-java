package com.postilon;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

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

  /** Posts a CSV as a file, with {@code params} as the form's other fields; those that are not text are sent as JSON. */
  JsonObject importCsv(String path, String filename, byte[] csv, Map<String, ?> params) {
    String boundary = "postilon-" + UUID.randomUUID();
    StringBuilder form = new StringBuilder();
    params.forEach((name, value) -> {
      if (value != null) {
        form.append("--").append(boundary).append("\r\nContent-Disposition: form-data; name=\"").append(name).append("\"\r\n\r\n")
            .append(value instanceof String ? value : Json.write(value)).append("\r\n");
      }
    });
    form.append("--").append(boundary).append("\r\nContent-Disposition: form-data; name=\"file\"; filename=\"").append(filename)
        .append("\"\r\nContent-Type: text/csv\r\n\r\n");
    ByteArrayOutputStream body = new ByteArrayOutputStream();
    body.writeBytes(form.toString().getBytes(StandardCharsets.UTF_8));
    body.writeBytes(csv);
    body.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
    return client.upload(path, body.toByteArray(), "multipart/form-data; boundary=" + boundary);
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
