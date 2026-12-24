package com.postilon;

import java.util.Map;

/**
 * Emails sent on their own when an event, segment or property change starts a run
 * (<a href="https://postilon.com/docs/automations">https://postilon.com/docs/automations</a>).
 */
public final class Automations extends Resource {
  Automations(Postilon client) {
    super(client);
  }

  /**
   * Creates a draft: {@code name}, {@code trigger} and {@code steps}; with {@code status}
   * {@code active}, it is activated too.
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/automations", params);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/automations", null);
  }

  /**
   * Newest first, without step content. Takes {@code status}, {@code limit} and {@code offset}.
   */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/automations", params);
  }

  /** With {@code stats} of its runs and emails. */
  public JsonObject get(String automationId) {
    return fetch("/v1/automations/" + id(automationId), null);
  }

  /** Changes a draft or paused automation; of an active one, only {@code name}. */
  public JsonObject update(String automationId, Map<String, ?> params) {
    return call("PATCH", "/v1/automations/" + id(automationId), params);
  }

  /** Deletes the automation and its runs. */
  public JsonObject delete(String automationId) {
    return call("DELETE", "/v1/automations/" + id(automationId), null);
  }

  /** Copies the automation, without its runs, into a new draft named "&lt;name&gt; (copy)". */
  public JsonObject duplicate(String automationId) {
    return call("POST", "/v1/automations/" + id(automationId) + "/duplicate", null);
  }

  /** Checks the automation and turns it on. */
  public JsonObject activate(String automationId) {
    return call("POST", "/v1/automations/" + id(automationId) + "/activate", null);
  }

  /** Stops new runs; runs in progress wait. */
  public JsonObject pause(String automationId) {
    return call("POST", "/v1/automations/" + id(automationId) + "/pause", null);
  }

  /**
   * Sends a {@code send_email} step, in any branch, as a test to up to 5 addresses:
   * {@code "to": ["you@acme.com"], "payload": { "plan": "free" }}, {@code payload} filling
   * {@code {{ event.* }}}.
   */
  public JsonObject testStep(String automationId, String stepKey, Map<String, ?> params) {
    return call("POST", "/v1/automations/" + id(automationId) + "/steps/" + id(stepKey) + "/test", params);
  }

  /** Like {@link #listRuns(String, Map)}, with the defaults. */
  public JsonObject listRuns(String automationId) {
    return fetch("/v1/automations/" + id(automationId) + "/runs", null);
  }

  /**
   * The automation's runs, newest first. Takes {@code status} (comma-separated, such as
   * {@code running,failed}), {@code limit} and {@code offset}.
   */
  public JsonObject listRuns(String automationId, Map<String, ?> params) {
    return fetch("/v1/automations/" + id(automationId) + "/runs", params);
  }

  /** One run, with the steps it went through. */
  public JsonObject getRun(String automationId, String runId) {
    return fetch("/v1/automations/" + id(automationId) + "/runs/" + id(runId), null);
  }

  /** Cancels a running or {@code quota_exceeded} run. */
  public JsonObject cancelRun(String automationId, String runId) {
    return call("POST", "/v1/automations/" + id(automationId) + "/runs/" + id(runId) + "/cancel", null);
  }

  /**
   * Retries a run without sending the event again; the automation must be active. A {@code failed}
   * run is retried once, within 30 days, if it sent no email, as a new run from the trigger
   * ({@code retry_of}); a {@code quota_exceeded} run goes on at once (402 {@code card_required}, or
   * 429 {@code marketing_limit_reached} while what held it is there). Returns the run that goes on.
   * It can send real email.
   */
  public JsonObject retryRun(String automationId, String runId) {
    return call("POST", "/v1/automations/" + id(automationId) + "/runs/" + id(runId) + "/retry", null);
  }
}
