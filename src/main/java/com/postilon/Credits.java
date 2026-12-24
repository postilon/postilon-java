package com.postilon;

import java.util.Map;

/** The workspace's credits. Credits are bought in the dashboard. */
public final class Credits extends Resource {
  Credits(Postilon client) {
    super(client);
  }

  /** Like {@link #get(Map)}, with the defaults. */
  public JsonObject get() {
    return fetch("/v1/credits", null);
  }

  /**
   * {@code GET /v1/credits}: {@code plan} (its {@code id}, {@code emails}, {@code used}, {@code resets_at}), {@code credit_balance}, {@code next_expiry} ({@code at} and
   * {@code credits}, or null), {@code live_sent_24h} (live recipients in the last 24 hours) and
   * {@code monthly_usage}. Takes {@code tz} (an IANA time zone for the months).
   */
  public JsonObject get(Map<String, ?> params) {
    return fetch("/v1/credits", params);
  }

  /** Like {@link #listLedger(Map)}, with the defaults. */
  public JsonObject listLedger() {
    return fetch("/v1/credits/ledger", null);
  }

  /**
   * {@code GET /v1/credits/ledger}: every change of the balance, newest first. Takes {@code limit}
   * and {@code offset}.
   */
  public JsonObject listLedger(Map<String, ?> params) {
    return fetch("/v1/credits/ledger", params);
  }
}
