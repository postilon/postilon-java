package com.postilon;

import java.util.Map;

/** Templates with a draft and published versions. */
public final class Templates extends Resource {
  Templates(Postilon client) {
    super(client);
  }

  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/templates", params);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/templates", null);
  }

  /** Takes {@code limit} and {@code offset}. */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/templates", params);
  }

  public JsonObject get(String templateId) {
    return fetch("/v1/templates/" + id(templateId), null);
  }

  /**
   * Changes the draft; emails keep using the published version until {@code publish}. Fields left
   * out (or empty) keep their current value; {@code variables} replaces the list ({@code []} clears
   * it).
   */
  public JsonObject update(String templateId, Map<String, ?> params) {
    return call("PATCH", "/v1/templates/" + id(templateId), params);
  }

  /** Publishes the draft: emails sent from then on use it. */
  public JsonObject publish(String templateId) {
    return call("POST", "/v1/templates/" + id(templateId) + "/publish", null);
  }

  /** Copies the draft into a new draft template named "&lt;name&gt; (copy)". */
  public JsonObject duplicate(String templateId) {
    return call("POST", "/v1/templates/" + id(templateId) + "/duplicate", null);
  }

  /** Like {@link #listVersions(String, Map)}, with the defaults. */
  public JsonObject listVersions(String templateId) {
    return fetch("/v1/templates/" + id(templateId) + "/versions", null);
  }

  /**
   * The versions the template was published in, newest first, without their content; the newest 50
   * are kept. Takes {@code limit} and {@code offset}.
   */
  public JsonObject listVersions(String templateId, Map<String, ?> params) {
    return fetch("/v1/templates/" + id(templateId) + "/versions", params);
  }

  public JsonObject getVersion(String templateId, int version) {
    return fetch("/v1/templates/" + id(templateId) + "/versions/" + version, null);
  }

  /** Copies a version into the draft, replacing it; emails use it once the draft is published. */
  public JsonObject restoreVersion(String templateId, int version) {
    return call("POST", "/v1/templates/" + id(templateId) + "/versions/" + version + "/restore", null);
  }

  /**
   * Lets one of your customers edit the template inside your product: put the session's {@code url}
   * in an iframe. Takes {@code origins} (the sites that may show it), {@code customer},
   * {@code can_publish} and {@code expires_in} (seconds). Call it from your server, for the person
   * who is signed in there. Needs a Scale plan.
   */
  public JsonObject createEditorSession(String templateId, Map<String, ?> params) {
    return call("POST", "/v1/templates/" + id(templateId) + "/editor-sessions", params);
  }

  /** Ends an editor session at once, such as when your customer signs out. */
  public JsonObject deleteEditorSession(String templateId, String sessionId) {
    return call("DELETE", "/v1/templates/" + id(templateId) + "/editor-sessions/" + id(sessionId), null);
  }

  public JsonObject delete(String templateId) {
    return call("DELETE", "/v1/templates/" + id(templateId), null);
  }
}
