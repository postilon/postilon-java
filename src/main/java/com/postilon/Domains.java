package com.postilon;

import java.util.Map;

/** The domains email is sent from. */
public final class Domains extends Resource {
  Domains(Postilon client) {
    super(client);
  }

  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/domains", params);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/domains", null);
  }

  /** Takes {@code limit} and {@code offset}. */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/domains", params);
  }

  public JsonObject get(String domainId) {
    return fetch("/v1/domains/" + id(domainId), null);
  }

  /** Checks the domain's DNS records now. */
  public JsonObject verify(String domainId) {
    return call("POST", "/v1/domains/" + id(domainId) + "/verify", null);
  }

  /**
   * {@code links} at which the owner of the domain approves adding its missing DNS records, when its
   * DNS is at Cloudflare; {@code supported} is false otherwise.
   */
  public JsonObject getConnectLink(String domainId) {
    return fetch("/v1/domains/" + id(domainId) + "/connect-link", null);
  }

  /**
   * The records DNS does not have yet as a zone file (BIND's format), to import at a DNS provider.
   */
  public String getZoneFile(String domainId) {
    return text(download("/v1/domains/" + id(domainId) + "/zone-file", null));
  }

  /**
   * {@code GET /v1/domains/{id}/dmarc}: what mail providers reported about the mail sent in the
   * domain's name, by sender, and its DMARC record. Takes {@code days}: 7, 30 (the default) or 90.
   */
  public JsonObject getDmarcReport(String domainId, Map<String, ?> params) {
    return fetch("/v1/domains/" + id(domainId) + "/dmarc", params);
  }

  /**
   * Turns open or click tracking on or off, or inbound email ({@code inbound_domain}, {@code ""} for
   * off).
   */
  public JsonObject update(String domainId, Map<String, ?> params) {
    return call("PATCH", "/v1/domains/" + id(domainId), params);
  }

  public JsonObject delete(String domainId) {
    return call("DELETE", "/v1/domains/" + id(domainId), null);
  }

  /**
   * {@code GET /v1/domains/{id}/tracking}: the custom tracking subdomain, with {@code hostname},
   * {@code status} ({@code pending}, {@code active} or {@code failed}), {@code record} (the CNAME to
   * add) and {@code error}.
   */
  public JsonObject getTracking(String domainId) {
    return fetch("/v1/domains/" + id(domainId) + "/tracking", null);
  }

  /**
   * {@code PUT /v1/domains/{id}/tracking}: sets the tracking subdomain, such as
   * {@code "subdomain": "links"}.
   */
  public JsonObject setTracking(String domainId, Map<String, ?> params) {
    return call("PUT", "/v1/domains/" + id(domainId) + "/tracking", params);
  }

  /** Checks the tracking subdomain's CNAME again now. */
  public JsonObject verifyTracking(String domainId) {
    return call("POST", "/v1/domains/" + id(domainId) + "/tracking/verify", null);
  }

  public JsonObject deleteTracking(String domainId) {
    return call("DELETE", "/v1/domains/" + id(domainId) + "/tracking", null);
  }
}
