# postilon

Java client for the [Postilon](https://postilon.com) transactional email API. Java 11 or later, no dependencies.

Full API documentation: [postilon.com/docs](https://postilon.com/docs).

## Install

Maven:

```xml
<dependency>
  <groupId>com.postilon</groupId>
  <artifactId>postilon</artifactId>
  <version>1.2.0</version>
</dependency>
```

Gradle: `implementation("com.postilon:postilon:1.2.0")`.

## Send an email

Create an API key in the dashboard under **API Keys**, and keep it in an environment variable.

```java
import com.postilon.JsonObject;
import com.postilon.Postilon;
import java.util.Map;

Postilon postilon = new Postilon(System.getenv("POSTILON_API_KEY"));

JsonObject email = postilon.emails().send(Map.of(
    "from", "Acme <hello@acme.com>",
    "to", "jane@example.com",
    "subject", "Your sign-in code",
    "html", "<p>Your code is <strong>482913</strong>.</p>",
    "text", "Your code is 482913."));
email.getString("id"); // "msg_…"
```

Fields have the API's own names, given as a `Map`. `Map.of` takes up to 10 fields and no `null`; `new JsonObject().with("from", …).with("to", …)` is a map without those limits. `send` takes every field of [`POST /v1/emails`](https://postilon.com/docs/sending): `cc`, `bcc`, `reply_to` (one address or a `List`), `headers`, `tags`, `attachments`, `template_id` with `variables` or, as in Resend, `template` with an `id` and `variables`, `scheduled_at` and `stream`.

Methods return the JSON answer as a `JsonObject`, a `Map<String, Object>` with `getString`, `getLong`, `getBoolean`, `getObject` and `getObjects` (a list of objects); its `toString()` is JSON.

`new Postilon(key, "http://localhost:8080", Duration.ofSeconds(10))` changes the API address and the time to wait for a connection and for an answer (30 seconds by default). Make one client and share it between threads. In Spring, make it a bean:

```java
@Bean
Postilon postilon(@Value("${postilon.api-key}") String apiKey) {
  return new Postilon(apiKey);
}
```

## Test keys

`ps_test_…` keys are for development: emails are accepted, rendered and reported like real ones, but nothing is delivered and nothing counts toward your plan, and any `from` address works. `ps_live_…` keys send real mail from a [verified domain](https://postilon.com/docs/domains).

## Idempotency

Pass an idempotency key, such as the order or event ID the email is for, so a retried request never sends twice:

```java
postilon.emails().send(
    Map.of("from", "billing@acme.com", "to", "jane@example.com", "subject", "Receipt for order #123", "text", "Thanks."),
    "receipt-order-123");
```

A retry with the same key and body returns the original response. The same key with a different body fails with `409 idempotency_key_reused`, so use one key per email.

## Errors

When the API answers with an error, the call throws a `PostilonException` with the HTTP status, the code and the message ([list of codes](https://postilon.com/docs/errors)). A network failure or timeout throws an `UncheckedIOException` with Java's own exception as its cause, such as `HttpTimeoutException`. Neither has to be declared. The client never sends an email again by itself.

```java
try {
  postilon.emails().send(Map.of("from", "hello@acme.com", "to", "jane@example.com", "subject", "Hi", "text", "Hi"));
} catch (PostilonException e) {
  if (e.getCode().equals("rate_limit_exceeded")) {
    e.getRateLimitReset(); // the Instant the window resets, or null
  } else {
    System.err.println(e.getStatus() + " " + e.getCode() + ": " + e.getMessage()); // 403 domain_not_verified: …
  }
}
```

## Batch and scheduling

`sendBatch` sends up to 1,000 emails in one request, by default all or nothing. Give a list of emails, or shared content with a `batch` of recipients:

```java
JsonObject result = postilon.emails().sendBatch(
    List.of(
        Map.of("from", "Acme <hello@acme.com>", "to", "jane@example.com", "subject", "Your receipt", "html", "<p>Thanks.</p>"),
        Map.of("from", "Acme <news@acme.com>", "to", "omar@example.com", "template_id", "tmpl_…", "scheduled_at", "tomorrow at 9am")),
    "receipts-2026-12-22", // idempotency key, or null
    "permissive"); // leaves out an email that fails a check and sends the others
result.getObjects("data"); // an id per accepted email
result.getObjects("errors"); // the index and message of those left out
```

`scheduled_at` is an `Instant` or a phrase such as `"in 1 hour"`, at most 30 days ahead. `emails().update(id, Map.of("scheduled_at", …))` moves a scheduled email and `emails().cancel(id)` cancels it.

## Attachments

A `byte[]` is sent in Base64, as the API takes files:

```java
JsonObject file = postilon.files().upload(Map.of(
    "filename", "terms.pdf", "content_type", "application/pdf", "content", Files.readAllBytes(Path.of("terms.pdf"))));

postilon.emails().send(Map.of(
    "from", "Acme <hello@acme.com>", "to", "jane@example.com", "subject", "Welcome",
    "html", "<img src=\"cid:logo\" alt=\"Acme\">",
    "attachments", List.of(
        Map.of("file_id", file.getString("id")),
        Map.of("filename", "logo.png", "content_type", "image/png", "content", Files.readAllBytes(Path.of("logo.png")), "content_id", "logo"))));
```

An attachment can also be the public URL of a file: `Map.of("path", "https://acme.com/terms.pdf")`.

## Verify webhooks

Each webhook request carries `X-Postilon-Signature: t=<unix>,v1=<hex>`. Verify it against the **raw** body, before any JSON parsing, with the endpoint's signing secret (`whsec_…`, returned when the endpoint is created). Signatures older than 5 minutes are refused; a `Duration` as the last argument changes that. In Spring:

```java
@PostMapping("/webhooks/postilon")
ResponseEntity<Void> postilon(
    @RequestBody byte[] body, @RequestHeader(name = "X-Postilon-Signature", required = false) String signature) {
  if (!Webhook.verifySignature(body, signature, System.getenv("POSTILON_WEBHOOK_SECRET"))) {
    return ResponseEntity.badRequest().build();
  }
  JsonObject event = JsonObject.parse(new String(body, StandardCharsets.UTF_8));
  // event.getString("type") is "email.bounced", …; event.getObject("data") has the email
  return ResponseEntity.ok().build();
}
```

Answer with a `2xx` within 8 seconds and do slow work afterwards. Events can arrive more than once and out of order, so use the event's `id` to ignore duplicates. See [Webhooks](https://postilon.com/docs/webhooks).

## Resources

| Resource | Methods |
| --- | --- |
| `emails()` | `send(params, idempotencyKey)`, `sendBatch(params, idempotencyKey, batchValidation)`, `get(emailId)`, `list(params)`, `listEvents(params)` (the events of all emails, for a warehouse), `update(emailId, params)`, `cancel(emailId)`, `resend(emailId, params, idempotencyKey)` ([send an email again](https://postilon.com/docs/sending#send-an-email-again)), `check(params)`, `validate(email)` and `validateBatch(emails)` (whether an address can receive mail; 40 credits each), `share(emailId)` (a link that shows the email for 48 hours), `exportCsv(params)` |
| `domains()` | `create(params)`, `list(params)`, `get(domainId)`, `verify(domainId)`, `getConnectLink(domainId)`, `getZoneFile(domainId)`, `getDmarcReport(domainId, params)`, `update(domainId, params)`, `delete(domainId)`, `getTracking(domainId)`, `setTracking(domainId, params)`, `verifyTracking(domainId)`, `deleteTracking(domainId)` |
| `templates()` | `create(params)`, `list(params)`, `get(templateId)`, `update(templateId, params)`, `publish(templateId)`, `duplicate(templateId)`, `listVersions(templateId, params)`, `getVersion(templateId, version)`, `restoreVersion(templateId, version)`, `createEditorSession(templateId, params)` and `deleteEditorSession(templateId, sessionId)` (your customer edits the template inside your product), `delete(templateId)` |
| `files()` | `upload(params)`, `list(params)`, `delete(fileId)` |
| `suppressions()` | `list(params)`, `create(params)`, `importCsv(csv, params)` and `exportCsv()` ([a list as CSV](https://postilon.com/docs/suppressions#import-and-export-a-list)), `delete(suppressionId)` |
| `webhooks()` | `create(params)`, `list(params)`, `get(webhookId)`, `update(webhookId, params)`, `delete(webhookId)`, `test(webhookId)`, `listEventTypes()`, `listDeliveries(params)`, `replayDelivery(deliveryId)`, `replayFailed(webhookId)`, `rotateSecret(webhookId, params)` ([change the signing secret](https://postilon.com/docs/webhooks#change-the-secret)), `verifySignature(rawBody, header, secret)` |
| `inbound()` | `list(params)`, `get(inboundId)`, `attachment(inboundId, index)`, `raw(inboundId)`, `forward(inboundId, params, idempotencyKey)` |
| `forwardingRules()` | `create(params)`, `list()`, `get(ruleId)`, `update(ruleId, params)`, `delete(ruleId)` |
| `streams()` | `list()`, `create(params)`, `get(name)`, `update(name, params)`, `delete(name)` |
| `inboxes()` | `create(params)`, `list()`, `get(inboxId)`, `update(inboxId, params)`, `delete(inboxId)`, `send(inboxId, params, idempotencyKey)`, `listThreads(inboxId, params)`, `searchThreads(inboxId, params)`, `getThread(inboxId, threadId)`, `updateThread(inboxId, threadId, params)`, `deleteThread(inboxId, threadId)`, `listThreadEmails(inboxId, threadId)`, `getThreadEmail(inboxId, threadId, emailId)`, `reply(inboxId, threadId, emailId, params, idempotencyKey)`, `forward(inboxId, threadId, emailId, params, idempotencyKey)`, `createDraft(inboxId, params)`, `listDrafts(inboxId, params)`, `getDraft(inboxId, draftId)`, `updateDraft(inboxId, draftId, params)`, `deleteDraft(inboxId, draftId)`, `sendDraft(inboxId, draftId, expectedUpdatedAt)`, `addDraftAttachment(inboxId, draftId, params)`, `deleteDraftAttachment(inboxId, draftId, attachmentId)`, `addThreadLabels(inboxId, threadId, params)`, `setThreadLabels(inboxId, threadId, params)`, `removeThreadLabel(inboxId, threadId, labelId)`, `listLabels(inboxId)`, `createLabel(inboxId, params)`, `updateLabel(inboxId, labelId, params)`, `deleteLabel(inboxId, labelId)` |
| `contacts()` | `create(params)`, `list(params)`, `exportCsv()`, `get(contact)`, `update(contact, params)`, `delete(contact)`, `listSegments(contact)`, `addToSegment(contact, segmentId)`, `removeFromSegment(contact, segmentId)`, `listTopics(contact)`, `listConsents(contact, params)`, `updateTopics(contact, params)`, `importCsv(csv, params)`, `listImports()`, `getImport(importId)` |
| `contactProperties()` | `create(params)`, `list()`, `get(propertyId)`, `update(propertyId, params)`, `delete(propertyId)` |
| `segments()` | `create(params)`, `list()`, `get(segmentId)`, `preview(conditions)`, `update(segmentId, params)`, `delete(segmentId)`, `listContacts(segmentId, params)` |
| `topics()` | `create(params)`, `list()`, `get(topicId)`, `update(topicId, params)`, `delete(topicId)` |
| `forms()` | `create(params)`, `list()`, `get(formId)`, `update(formId, params)`, `delete(formId)`, `listSubmissions(formId, params)` |
| `broadcasts()` | `create(params)`, `list(params)`, `get(broadcastId)`, `update(broadcastId, params)`, `delete(broadcastId)`, `send(broadcastId, params)`, `cancel(broadcastId)`, `chooseWinner(broadcastId, winner)`, `duplicate(broadcastId)`, `test(broadcastId, params)`, `listRecipients(broadcastId, params)`, `exportRecipientsCsv(broadcastId)` |
| `automations()` | `create(params)`, `list(params)`, `get(automationId)`, `update(automationId, params)`, `delete(automationId)`, `duplicate(automationId)`, `activate(automationId)`, `pause(automationId)`, `testStep(automationId, stepKey, params)`, `listRuns(automationId, params)`, `getRun(automationId, runId)`, `cancelRun(automationId, runId)`, `retryRun(automationId, runId)` |
| `events()` | `send(params, idempotencyKey)`, `create(params)`, `list()`, `get(event)`, `update(event, params)`, `delete(event)` |
| `analytics()` | `get(params)` |
| `marketing()` | `usage()`, `getSettings()`, `updateSettings(params)` |
| `apiKeys()` | `create(params)`, `list(params)`, `pause(apiKeyId)`, `resume(apiKeyId)`, `revoke(apiKeyId)`, `delete(apiKeyId)` |
| `credits()` | `get(params)`, `listLedger(params)` |
| `workspaces()` | `usage()`, `listAuditLog(params)` (who changed what; needs a key with `audit_log: read`) |

`params` are the fields or filters of the [API reference](https://postilon.com/docs/api), as a `Map`. The `params` of a list or export, and an `idempotencyKey`, can be left out.

Lists return `object` (`"list"`), `data`, `count`, `total` and `has_more`, and take `limit` (100 by default, at most 1000) and `offset`, newest first. A list method shown without `params` returns everything at once.

```java
long offset = 0;
JsonObject page;
do {
  page = postilon.emails().list(Map.of("status", "bounced", "limit", 100, "offset", offset));
  for (JsonObject email : page.getObjects("data")) {
    System.out.println(email.getString("id") + " " + email.get("to"));
  }
  offset += page.getLong("count");
} while (page.getBoolean("has_more"));
```

## Development

`./test.sh` compiles the library and runs its tests, with a JDK alone; `mvn package` builds the jar.

## License

MIT, see [LICENSE](./LICENSE).
