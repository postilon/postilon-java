package com.postilon;

import java.util.Map;

/** The marketing plan's usage, and the settings broadcasts share. */
public final class Marketing extends Resource {
  Marketing(Postilon client) {
    super(client);
  }

  /**
   * Contacts, segments and broadcast emails this month against the plan,
   * {@code automation_runs_this_month}, {@code card_saved} and {@code available}.
   */
  public JsonObject usage() {
    return fetch("/v1/marketing/usage", null);
  }

  /** The postal address broadcasts show ({@code postal_address}). */
  public JsonObject getSettings() {
    return fetch("/v1/marketing/settings", null);
  }

  /** {@code "postal_address": …}. */
  public JsonObject updateSettings(Map<String, ?> params) {
    return call("PUT", "/v1/marketing/settings", params);
  }
}
