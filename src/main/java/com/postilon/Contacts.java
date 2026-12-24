package com.postilon;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/**
 * The people broadcasts go to
 * (<a href="https://postilon.com/docs/audience">https://postilon.com/docs/audience</a>). A contact
 * is named by its ID or its email address.
 */
public final class Contacts extends Resource {
  Contacts(Postilon client) {
    super(client);
  }

  /**
   * {@code email}, with optional {@code first_name}, {@code last_name}, {@code language},
   * {@code unsubscribed}, {@code properties}, {@code segments} ({@code [{ "id": "seg_…" }]}) and {@code topics}
   * ({@code [{ "id": "top_…", "subscription": "opt_in" }]}).
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/contacts", params);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/contacts", null);
  }

  /**
   * Newest first; {@code q} searches the address and names, {@code segment_id} keeps one segment's
   * contacts. Takes {@code q}, {@code segment_id}, {@code limit} and {@code offset}.
   */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/contacts", params);
  }

  /**
   * {@code GET /v1/contacts/export.csv}: every contact as CSV text, oldest first, with one column
   * per property.
   */
  public String exportCsv() {
    return text(download("/v1/contacts/export.csv", null));
  }

  public JsonObject get(String contact) {
    return fetch("/v1/contacts/" + id(contact), null);
  }

  /**
   * Changes only the fields given; {@code properties} are merged, and a {@code null} value removes
   * one.
   */
  public JsonObject update(String contact, Map<String, ?> params) {
    return call("PATCH", "/v1/contacts/" + id(contact), params);
  }

  public JsonObject delete(String contact) {
    return call("DELETE", "/v1/contacts/" + id(contact), null);
  }

  /** The contact's segments. */
  public JsonObject listSegments(String contact) {
    return fetch("/v1/contacts/" + id(contact) + "/segments", null);
  }

  public JsonObject addToSegment(String contact, String segmentId) {
    return call("POST", "/v1/contacts/" + id(contact) + "/segments/" + id(segmentId), null);
  }

  public JsonObject removeFromSegment(String contact, String segmentId) {
    return call("DELETE", "/v1/contacts/" + id(contact) + "/segments/" + id(segmentId), null);
  }

  /** The contact's subscription to every topic. */
  public JsonObject listTopics(String contact) {
    return fetch("/v1/contacts/" + id(contact) + "/topics", null);
  }

  /** The changes of the contact's subscriptions, newest first: when and how it opted in or out. */
  public JsonObject listConsents(String contact) {
    return listConsents(contact, null);
  }

  /** As {@link #listConsents(String)}, with {@code limit} and {@code offset}. */
  public JsonObject listConsents(String contact, Map<String, ?> params) {
    return fetch("/v1/contacts/" + id(contact) + "/consents", params);
  }

  /** {@code "topics": [{ "id": "top_…", "subscription": "opt_in" or "opt_out" }]}. */
  public JsonObject updateTopics(String contact, Map<String, ?> params) {
    return call("PATCH", "/v1/contacts/" + id(contact) + "/topics", params);
  }

  /** Like {@link #importCsv(byte[], Map)}, adding and updating contacts without segments or topics. */
  public JsonObject importCsv(byte[] csv) {
    return importCsv(csv, Map.of());
  }

  /**
   * {@code POST /v1/contacts/imports}: imports a CSV file with a header row, all or nothing. Takes
   * {@code column_map}, {@code on_conflict} ({@code upsert} or {@code skip}), {@code segments} and
   * {@code topics}, such as {@code Map.of("segments", List.of(Map.of("id", "seg_…")))}.
   */
  public JsonObject importCsv(byte[] csv, Map<String, ?> params) {
    String boundary = "postilon-" + UUID.randomUUID();
    StringBuilder form = new StringBuilder();
    params.forEach((name, value) -> {
      if (value != null) {
        form.append("--").append(boundary).append("\r\nContent-Disposition: form-data; name=\"").append(name).append("\"\r\n\r\n")
            .append(value instanceof String ? value : Json.write(value)).append("\r\n");
      }
    });
    form.append("--").append(boundary)
        .append("\r\nContent-Disposition: form-data; name=\"file\"; filename=\"contacts.csv\"\r\nContent-Type: text/csv\r\n\r\n");
    ByteArrayOutputStream body = new ByteArrayOutputStream();
    body.writeBytes(form.toString().getBytes(StandardCharsets.UTF_8));
    body.writeBytes(csv);
    body.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
    return client.upload("/v1/contacts/imports", body.toByteArray(), "multipart/form-data; boundary=" + boundary);
  }

  /** Recent imports. */
  public JsonObject listImports() {
    return fetch("/v1/contacts/imports", null);
  }

  public JsonObject getImport(String importId) {
    return fetch("/v1/contacts/imports/" + id(importId), null);
  }
}
