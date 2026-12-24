package com.postilon;

import java.util.Map;

/** The workspace of the API key. */
public final class Workspaces extends Resource {
  Workspaces(Postilon client) {
    super(client);
  }

  /**
   * {@code GET /v1/workspaces/usage}: {@code domains}, {@code domains_limit} ({@code -1} for no
   * limit), {@code api_rate_limit} (requests per second), {@code members} and {@code invited}.
   */
  public JsonObject usage() {
    return fetch("/v1/workspaces/usage", null);
  }

  /**
   * {@code GET /v1/workspaces/audit-log}: who changed what, and who signed in, newest first; kept for
   * a year. Needs a key with the scope {@code custom} and the permission {@code audit_log: read},
   * which an Owner or Admin makes in the dashboard.
   *
   * @param params {@code type} (the part of the action before the dot), {@code actor} (a user ID, or
   *     {@code api}), {@code days} (1, 7, 30, 90 or 365), {@code from}, {@code to}, {@code tz},
   *     {@code limit} and {@code offset}
   */
  public JsonObject listAuditLog(Map<String, ?> params) {
    return fetch("/v1/workspaces/audit-log", params);
  }
}
