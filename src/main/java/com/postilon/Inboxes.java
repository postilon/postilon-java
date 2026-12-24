package com.postilon;

import java.util.Map;

/**
 * Mailboxes on an inbound domain, with threads to read, label and answer
 * (<a href="https://postilon.com/docs/inboxes">https://postilon.com/docs/inboxes</a>).
 * {@code inboxId} is the inbox's ID ({@code ibx_…}) or its address.
 */
public final class Inboxes extends Resource {
  Inboxes(Postilon client) {
    super(client);
  }

  /**
   * {@code email_address} (on an inbound domain), with optional {@code name} and {@code from_name}.
   */
  public JsonObject create(Map<String, ?> params) {
    return call("POST", "/v1/inboxes", params);
  }

  /** Every inbox, newest first, in one list. */
  public JsonObject list() {
    return fetch("/v1/inboxes", null);
  }

  public JsonObject get(String inboxId) {
    return fetch("/v1/inboxes/" + id(inboxId), null);
  }

  /** Changes {@code name} or {@code from_name} ({@code ""} removes it). */
  public JsonObject update(String inboxId, Map<String, ?> params) {
    return call("PATCH", "/v1/inboxes/" + id(inboxId), params);
  }

  /** Deletes the inbox with its threads and labels. */
  public JsonObject delete(String inboxId) {
    return call("DELETE", "/v1/inboxes/" + id(inboxId), null);
  }

  /** Like {@link #send(String, Map, String)}, without an idempotency key. */
  public JsonObject send(String inboxId, Map<String, ?> params) {
    return send(inboxId, params, null);
  }

  /**
   * {@code POST /v1/inboxes/{inbox_id}/emails}: sends a new email from the inbox, starting a thread:
   * {@code to}, {@code cc}, {@code bcc}, {@code subject}, {@code html} or {@code text},
   * {@code attachments}. Needs a live key. {@code idempotencyKey} is sent as the
   * {@code Idempotency-Key} header.
   */
  public JsonObject send(String inboxId, Map<String, ?> params, String idempotencyKey) {
    return call("POST", "/v1/inboxes/" + id(inboxId) + "/emails", params, idempotencyKey);
  }

  /** Like {@link #listThreads(String, Map)}, with the defaults. */
  public JsonObject listThreads(String inboxId) {
    return fetch("/v1/inboxes/" + id(inboxId) + "/threads", null);
  }

  /**
   * Threads, most recently active first. Takes {@code folders} (comma-separated, default
   * {@code inbox}), {@code labels} (comma-separated label IDs), {@code read} ({@code true} or
   * {@code false}), {@code assignee} (a member's email address, or {@code none}), {@code q},
   * {@code limit} and {@code offset}.
   */
  public JsonObject listThreads(String inboxId, Map<String, ?> params) {
    return fetch("/v1/inboxes/" + id(inboxId) + "/threads", params);
  }

  /**
   * Like {@code listThreads}, with the search in {@code query}: it matches the subject, the
   * addresses and the text of the messages.
   */
  public JsonObject searchThreads(String inboxId, Map<String, ?> params) {
    return fetch("/v1/inboxes/" + id(inboxId) + "/threads/search", params);
  }

  public JsonObject getThread(String inboxId, String threadId) {
    return fetch(threadPath(inboxId, threadId), null);
  }

  /**
   * Marks it read or unread with {@code read}, moves it with {@code folder} ({@code inbox},
   * {@code archive}, {@code spam} or {@code trash}), or assigns it with {@code assignee_email} (an
   * active member's; {@code null} for nobody).
   */
  public JsonObject updateThread(String inboxId, String threadId, Map<String, ?> params) {
    return call("PATCH", threadPath(inboxId, threadId), params);
  }

  /** Moves the thread to the trash. */
  public JsonObject deleteThread(String inboxId, String threadId) {
    return call("DELETE", threadPath(inboxId, threadId), null);
  }

  /** The thread's messages, oldest first, with their content. */
  public JsonObject listThreadEmails(String inboxId, String threadId) {
    return fetch(threadPath(inboxId, threadId) + "/emails", null);
  }

  public JsonObject getThreadEmail(String inboxId, String threadId, String emailId) {
    return fetch(threadPath(inboxId, threadId) + "/emails/" + id(emailId), null);
  }

  /** Like {@link #reply(String, String, String, Map, String)}, without an idempotency key. */
  public JsonObject reply(String inboxId, String threadId, String emailId, Map<String, ?> params) {
    return reply(inboxId, threadId, emailId, params, null);
  }

  /**
   * Replies to a message of the thread: {@code html} or {@code text}, and optionally
   * {@code subject}, {@code cc}, {@code bcc}, {@code reply_all} and {@code attachments}. Needs a
   * live key. {@code idempotencyKey} is sent as the {@code Idempotency-Key} header.
   */
  public JsonObject reply(String inboxId, String threadId, String emailId, Map<String, ?> params, String idempotencyKey) {
    return call("POST", threadPath(inboxId, threadId) + "/emails/" + id(emailId) + "/reply", params, idempotencyKey);
  }

  /** Like {@link #forward(String, String, String, Map, String)}, without an idempotency key. */
  public JsonObject forward(String inboxId, String threadId, String emailId, Map<String, ?> params) {
    return forward(inboxId, threadId, emailId, params, null);
  }

  /**
   * Sends a message of the thread on, with its attachments: {@code to}, and optionally {@code cc},
   * {@code bcc}, {@code subject}, a note in {@code html} or {@code text}, and more
   * {@code attachments}. Needs a live key. {@code idempotencyKey} is sent as the
   * {@code Idempotency-Key} header.
   */
  public JsonObject forward(String inboxId, String threadId, String emailId, Map<String, ?> params, String idempotencyKey) {
    return call("POST", threadPath(inboxId, threadId) + "/emails/" + id(emailId) + "/forward", params, idempotencyKey);
  }

  /**
   * Saves an email to send later: {@code to}, {@code cc}, {@code bcc}, {@code subject}, {@code html}
   * or {@code text}. With {@code thread_id} and {@code reply_to_email_id} it answers that message,
   * {@code reply_all} too; a message has one draft at a time, so asking for a second returns the
   * first.
   */
  public JsonObject createDraft(String inboxId, Map<String, ?> params) {
    return call("POST", "/v1/inboxes/" + id(inboxId) + "/drafts", params);
  }

  /** Like {@link #listDrafts(String, Map)}, with the defaults. */
  public JsonObject listDrafts(String inboxId) {
    return fetch("/v1/inboxes/" + id(inboxId) + "/drafts", null);
  }

  /** Drafts, last changed first. Takes {@code thread_id}, {@code limit} and {@code offset}. */
  public JsonObject listDrafts(String inboxId, Map<String, ?> params) {
    return fetch("/v1/inboxes/" + id(inboxId) + "/drafts", params);
  }

  public JsonObject getDraft(String inboxId, String draftId) {
    return fetch(draftPath(inboxId, draftId), null);
  }

  /** Changes the fields given; {@code html} or {@code text} replaces both. */
  public JsonObject updateDraft(String inboxId, String draftId, Map<String, ?> params) {
    return call("PATCH", draftPath(inboxId, draftId), params);
  }

  /** Discards the draft. */
  public JsonObject deleteDraft(String inboxId, String draftId) {
    return call("DELETE", draftPath(inboxId, draftId), null);
  }

  /**
   * Sends the draft, which is then gone. Needs a live key. A draft is sent once: sending it again
   * returns the same email.
   */
  public JsonObject sendDraft(String inboxId, String draftId) {
    return call("POST", draftPath(inboxId, draftId) + "/send", null);
  }

  /**
   * Sends the draft unless it was changed after {@code expectedUpdatedAt}, its {@code updated_at} as
   * you last read it ({@code 409 draft_changed}).
   */
  public JsonObject sendDraft(String inboxId, String draftId, String expectedUpdatedAt) {
    return call("POST", draftPath(inboxId, draftId) + "/send", Map.of("expected_updated_at", expectedUpdatedAt));
  }

  /**
   * Attaches a file, up to 20 to a draft, and returns the draft: {@code filename} and {@code content}
   * in Base64, with a {@code content_type} or, for an inline image, a {@code content_id}.
   */
  public JsonObject addDraftAttachment(String inboxId, String draftId, Map<String, ?> params) {
    return call("POST", draftPath(inboxId, draftId) + "/attachments", params);
  }

  /** Removes a file from the draft and returns the draft. */
  public JsonObject deleteDraftAttachment(String inboxId, String draftId, String attachmentId) {
    return call("DELETE", draftPath(inboxId, draftId) + "/attachments/" + id(attachmentId), null);
  }

  /** Adds labels to the thread: {@code "labels": ["lbl_…"]}. */
  public JsonObject addThreadLabels(String inboxId, String threadId, Map<String, ?> params) {
    return call("POST", threadPath(inboxId, threadId) + "/labels", params);
  }

  /** Replaces the thread's labels: {@code "labels": ["lbl_…"]} ({@code []} clears them). */
  public JsonObject setThreadLabels(String inboxId, String threadId, Map<String, ?> params) {
    return call("PUT", threadPath(inboxId, threadId) + "/labels", params);
  }

  public JsonObject removeThreadLabel(String inboxId, String threadId, String labelId) {
    return call("DELETE", threadPath(inboxId, threadId) + "/labels/" + id(labelId), null);
  }

  /** The inbox's labels, oldest first, in one list. */
  public JsonObject listLabels(String inboxId) {
    return fetch("/v1/inboxes/" + id(inboxId) + "/labels", null);
  }

  /** {@code name}, and {@code color} as {@code #RRGGBB} (picked for you when left out). */
  public JsonObject createLabel(String inboxId, Map<String, ?> params) {
    return call("POST", "/v1/inboxes/" + id(inboxId) + "/labels", params);
  }

  public JsonObject updateLabel(String inboxId, String labelId, Map<String, ?> params) {
    return call("PATCH", "/v1/inboxes/" + id(inboxId) + "/labels/" + id(labelId), params);
  }

  /** Deletes the label; it leaves every thread. */
  public JsonObject deleteLabel(String inboxId, String labelId) {
    return call("DELETE", "/v1/inboxes/" + id(inboxId) + "/labels/" + id(labelId), null);
  }

  private static String draftPath(String inboxId, String draftId) {
    return "/v1/inboxes/" + id(inboxId) + "/drafts/" + id(draftId);
  }

  private static String threadPath(String inboxId, String threadId) {
    return "/v1/inboxes/" + id(inboxId) + "/threads/" + id(threadId);
  }
}
