package com.postilon;

import java.util.List;
import java.util.Map;

/** Sending email, and the emails sent. */
public final class Emails extends Resource {
  Emails(Postilon client) {
    super(client);
  }

  /** Like {@link #send(Map, String)}, without an idempotency key. */
  public JsonObject send(Map<String, ?> params) {
    return send(params, null);
  }

  /**
   * {@code POST /v1/emails}. {@code idempotencyKey} is sent as the {@code Idempotency-Key} header: a
   * retry with the same key and body returns the original response instead of sending again. Without
   * {@code stream}, the email goes in the API key's stream, else {@code transactional}.
   */
  public JsonObject send(Map<String, ?> params, String idempotencyKey) {
    return call("POST", "/v1/emails", params, idempotencyKey);
  }

  /** Like {@link #sendBatch(List, String, String)}, all or nothing and without an idempotency key. */
  public JsonObject sendBatch(List<? extends Map<String, ?>> emails) {
    return sendBatch(emails, null, null);
  }

  /** Like {@link #sendBatch(Map, String, String)}, all or nothing and without an idempotency key. */
  public JsonObject sendBatch(Map<String, ?> params) {
    return sendBatch(params, null, null);
  }

  /**
   * {@code POST /v1/emails/batch}: up to 1,000 whole emails, each with its own {@code from}, {@code to},
   * content and {@code scheduled_at} (as Resend's batch send, without {@code attachments}). One email
   * that cannot be sent refuses the whole batch; with {@code batchValidation} {@code "permissive"} it is
   * left out and listed in the answer's {@code errors} instead. {@code idempotencyKey} covers the whole
   * batch. Either can be null.
   */
  public JsonObject sendBatch(List<? extends Map<String, ?>> emails, String idempotencyKey, String batchValidation) {
    return client.batch(emails, idempotencyKey, batchValidation);
  }

  /** Like {@link #sendBatch(List, String, String)}, with shared content and a {@code batch} of recipients. */
  public JsonObject sendBatch(Map<String, ?> params, String idempotencyKey, String batchValidation) {
    return client.batch(params, idempotencyKey, batchValidation);
  }

  /** {@code GET /v1/emails/{id}}, with its events. */
  public JsonObject get(String emailId) {
    return fetch("/v1/emails/" + id(emailId), null);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/emails", null);
  }

  /**
   * {@code GET /v1/emails}, newest first. Takes {@code limit}, {@code offset}, {@code status},
   * {@code q} (searches the subject, ID, sender and recipients), {@code source} ({@code api} or
   * {@code smtp}), {@code stream}, {@code api_key_id} (emails sent with this API key), {@code days},
   * or {@code from} and {@code to} ({@code YYYY-MM-DD}, in the time zone {@code tz}), {@code tag}
   * ({@code name:value}, or a name) and {@code template_id}.
   */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/emails", params);
  }

  /** Like {@link #listEvents(Map)}, with the defaults. */
  public JsonObject listEvents() {
    return fetch("/v1/emails/events", null);
  }

  /**
   * {@code GET /v1/emails/events}: the events of all emails, oldest first, for copying them into a
   * warehouse. Takes {@code after} (the last answer's {@code next_cursor}), {@code type} (such as
   * {@code email.delivered,email.bounced}), {@code since} (RFC 3339) and {@code limit} (100, at most
   * 1,000). An event is listed about a minute after it was recorded.
   */
  public JsonObject listEvents(Map<String, ?> params) {
    return fetch("/v1/emails/events", params);
  }

  /**
   * {@code PATCH /v1/emails/{id}}: moves a scheduled email to a new {@code scheduled_at} in the
   * future ({@code 400 invalid_scheduled_at} otherwise), and adds an {@code email.rescheduled}
   * event. Fails with {@code 409 cannot_reschedule} once it is no longer {@code scheduled}.
   */
  public JsonObject update(String emailId, Map<String, ?> params) {
    return call("PATCH", "/v1/emails/" + id(emailId), params);
  }

  /**
   * {@code POST /v1/emails/{id}/cancel}: a queued or scheduled email; fails with
   * {@code 409 cannot_cancel} once delivery started.
   */
  public JsonObject cancel(String emailId) {
    return call("POST", "/v1/emails/" + id(emailId) + "/cancel", null);
  }

  /** Like {@link #resend(String, Map, String)}, to the same people. */
  public JsonObject resend(String emailId) {
    return resend(emailId, null, null);
  }

  /** Like {@link #resend(String, Map, String)}, without an idempotency key. */
  public JsonObject resend(String emailId, Map<String, ?> params) {
    return resend(emailId, params, null);
  }

  /**
   * {@code POST /v1/emails/{id}/resend}: sends an email again, as a new email with the same content,
   * to the same people or to those in {@code to}. For email sent through the API or SMTP whose
   * content is still stored; fails with {@code 409 cannot_resend} while it waits to be sent.
   * {@code idempotencyKey} is sent as the {@code Idempotency-Key} header.
   */
  public JsonObject resend(String emailId, Map<String, ?> params, String idempotencyKey) {
    return call("POST", "/v1/emails/" + id(emailId) + "/resend", params, idempotencyKey);
  }

  /**
   * {@code POST /v1/emails/check}: looks for problems in an email without sending it, and opens its
   * links. Takes {@code from}, {@code subject}, {@code html} and {@code text}. At most 20 a minute.
   */
  public JsonObject check(Map<String, ?> params) {
    return call("POST", "/v1/emails/check", params);
  }

  /**
   * {@code POST /v1/emails/validate}: whether mail to an address is likely to arrive, without
   * sending any: {@code result} is {@code deliverable}, {@code risky} or {@code undeliverable},
   * with a {@code reason}. 40 credits per address, for workspaces with a paid plan; at most 10 a
   * second.
   */
  public JsonObject validate(String email) {
    return call("POST", "/v1/emails/validate", Map.of("email", email));
  }

  /**
   * {@code POST /v1/emails/validate/batch}: {@code validate} for 1 to 100 addresses at once, about 10
   * a second: {@code data} in the order of the request, and {@code credits_used}. Credits for all are
   * needed at the start; an address listed twice costs once, and one without an answer
   * ({@code unknown}) nothing.
   */
  public JsonObject validateBatch(List<String> emails) {
    return call("POST", "/v1/emails/validate/batch", Map.of("emails", emails));
  }

  /**
   * {@code POST /v1/emails/{id}/share}: a link ({@code url}) that shows the email to anyone who has
   * it, until {@code expires_at}, 48 hours later. It cannot be taken back, so do not share an email
   * with a password reset link or a code in it.
   */
  public JsonObject share(String emailId) {
    return call("POST", "/v1/emails/" + id(emailId) + "/share", null);
  }

  /** Like {@link #exportCsv(Map)}, without filters. */
  public String exportCsv() {
    return text(download("/v1/emails/export.csv", null));
  }

  /**
   * {@code GET /v1/emails/export.csv}: the workspace's emails as CSV text, newest first; all of
   * them, or those the filters of {@code list} match (without {@code limit} and {@code offset}).
   */
  public String exportCsv(Map<String, ?> params) {
    return text(download("/v1/emails/export.csv", params));
  }
}
