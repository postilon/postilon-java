package com.postilon;

import java.util.Map;

/** The workspace's sending numbers. */
public final class Analytics extends Resource {
  Analytics(Postilon client) {
    super(client);
  }

  /** Like {@link #get(Map)}, with the defaults. */
  public JsonObject get() {
    return fetch("/v1/analytics", null);
  }

  /**
   * {@code GET /v1/analytics}: the workspace's emails per day, with {@code series}, {@code totals},
   * {@code rates}, {@code domains}, {@code providers} (per mailbox provider), {@code tags},
   * {@code templates}, {@code links} (clicks per link) and {@code bounces}. Takes {@code days}
   * (default 30, at most 366) or {@code from} and {@code to} ({@code YYYY-MM-DD}), {@code tz} (an
   * IANA time zone), and the filters {@code status}, {@code source}, {@code stream}, {@code domain},
   * {@code tag} ({@code name:value}, or a name) and {@code template_id}.
   */
  public JsonObject get(Map<String, ?> params) {
    return fetch("/v1/analytics", params);
  }
}
