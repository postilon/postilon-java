package com.postilon;

import java.util.Map;

/** Addresses that are not sent to, such as after a bounce. */
public final class Suppressions extends Resource {
  Suppressions(Postilon client) {
    super(client);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/suppressions", null);
  }

  /** Takes {@code q} (addresses that contain a text), {@code limit} and {@code offset}. */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/suppressions", params);
  }

  /**
   * {@code email_address}, with optional {@code reason} (default {@code manual}) and {@code stream}
   * (left out: every stream).
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/suppressions", params);
  }

  /** Like {@link #importCsv(byte[], Map)}, with the reason {@code manual} and for every stream. */
  public JsonObject importCsv(byte[] csv) {
    return importCsv(csv, Map.of());
  }

  /**
   * {@code POST /v1/suppressions/import}: adds the addresses of a CSV file, all or nothing. Of its
   * columns, {@code email} is needed, and {@code reason} and {@code stream} are read; a file with
   * only addresses, one on each line, needs no header row. Takes {@code reason} (default
   * {@code manual}) and {@code stream}, for rows that have none. Addresses already on the list stay
   * as they are, and no {@code suppression.added} events are sent.
   */
  public JsonObject importCsv(byte[] csv, Map<String, ?> params) {
    return importCsv("/v1/suppressions/import", "suppressions.csv", csv, params);
  }

  /**
   * {@code GET /v1/suppressions/export.csv}: every suppression as CSV text, oldest first, with the
   * columns an import reads.
   */
  public String exportCsv() {
    return text(download("/v1/suppressions/export.csv", null));
  }

  /** Removes a suppression ({@code sup_…}), so the address can be sent to again. */
  public JsonObject delete(String suppressionId) {
    return call("DELETE", "/v1/suppressions/" + id(suppressionId), null);
  }
}
