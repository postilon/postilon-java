package com.postilon;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * The library's tests, which need nothing but Java: {@code ./test.sh} compiles and runs them against an
 * API on localhost that records each request and gives the answer the test sets.
 */
public final class Checks {
  static final class Call {
    String verb;
    String path;
    Headers headers;
    byte[] body;

    String text() {
      return new String(body, StandardCharsets.UTF_8);
    }
  }

  static final List<Call> calls = new ArrayList<>();
  static int status;
  static byte[] answer;
  static Map<String, String> answerHeaders;
  static String url;
  static Postilon client;

  static final JsonObject BATCH = map("from", "a@acme.com", "stream", "receipts", "batch", List.of(map("to", "b@example.com", "variables", map("n", "1", "total", 19.9))));
  static final JsonObject AUTOMATION = map("name", "Welcome", "trigger", map("type", "event", "event_name", "user.signed_up"), "steps", List.of(map("key", "wait", "type", "delay", "config", map("duration", "1d"))), "status", "active");
  static final JsonObject BRANCHED = map("steps", List.of(map("key", "is_pro", "type", "condition", "config", map("type", "rule", "field", "event.plan", "operator", "eq", "value", "pro"), "branches", map("condition_met", List.of(map("key", "has_plan", "type", "condition", "config", map("type", "rule", "field", "contact.plan", "operator", "exists"), "branches", map("condition_met", List.of(), "condition_not_met", List.of()))), "condition_not_met", List.of(map("key", "wait", "type", "delay", "config", map("duration", "3 days")))))));
  static final JsonObject BROADCAST = map("name", "December news", "from", "Acme <news@acme.com>", "subject", "News", "segment_id", "seg_1", "html", "<a href=\"{{ unsubscribe_url }}\">Unsubscribe</a>", "send", true, "scheduled_at", "2026-12-24T09:00:00+07:00");
  static final JsonObject CONTACT = map("email", "jane@example.com", "first_name", "Jane", "properties", map("plan", "pro"), "segments", List.of(map("id", "seg_1")), "topics", List.of(map("id", "top_1", "subscription", "opt_in")));
  static final JsonObject CONTACT_STEPS = map("steps", List.of(map("key", "join", "type", "add_to_segment", "config", map("segment_id", "seg_1")), map("key", "mark", "type", "contact_update", "config", map("first_name", "Ann", "properties", map("plan", "pro", "trial_ends", null)))));
  static final JsonObject EXITS = map("exit_events", List.of(map("event_name", "order.paid")));
  static final JsonObject IS_PRO = map("type", "rule", "field", "contact.properties.plan", "operator", "eq", "value", "pro");
  static final JsonObject KEY = map("name", "Billing service", "scope", "sending_access", "environment", "live", "expires_in_days", 90, "domain_id", "dom_1", "stream", "receipts");
  static final JsonObject MORE_STEPS = map("steps", List.of(map("key", "once", "type", "skip_repeats", "config", map("skip", "for", "duration", "7 days")), map("key", "wait", "type", "wait_for_event", "config", map("event_name", "order.paid", "timeout", "1 day", "filter_rule", map("type", "rule", "field", "event.order_id", "operator", "eq", "value", map("var", "event.order_id")))), map("key", "save", "type", "contact_update", "config", map("first_name", map("var", "event.first_name"), "properties", map("plan", map("var", "event.plan")))), map("key", "stop", "type", "topic_update", "config", map("topic_id", "top_1", "subscription", "opt_out")), map("key", "remove", "type", "contact_delete", "config", List.of())));
  static final JsonObject TOPIC = map("name", "Product news", "description", "What we ship", "default_subscription", "opt_in", "visibility", "public");

  public static void main(String[] args) throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/", exchange -> {
      Call call = new Call();
      call.verb = exchange.getRequestMethod();
      call.path = exchange.getRequestURI().toString();
      call.headers = exchange.getRequestHeaders();
      call.body = exchange.getRequestBody().readAllBytes();
      calls.add(call);
      answerHeaders.forEach(exchange.getResponseHeaders()::set);
      exchange.sendResponseHeaders(status, answer.length == 0 ? -1 : answer.length);
      exchange.getResponseBody().write(answer);
      exchange.close();
    });
    server.start();
    url = "http://127.0.0.1:" + server.getAddress().getPort();
    client = new Postilon("ps_test_abc123", url + "/", Duration.ofSeconds(5));

    int failed = 0;
    int ran = 0;
    for (Method test : Checks.class.getDeclaredMethods()) {
      if (!test.getName().startsWith("test")) {
        continue;
      }
      calls.clear();
      answer(200, "{}");
      ran++;
      try {
        test.invoke(null);
      } catch (ReflectiveOperationException e) {
        failed++;
        System.err.println("FAILED " + test.getName());
        e.getCause().printStackTrace();
      }
    }
    server.stop(0);
    System.out.println(ran + " tests, " + failed + " failed");
    System.exit(failed == 0 && ran > 0 ? 0 : 1);
  }

  static void testEveryMethodMakesItsRequest() {
    answer(200, "{\"object\":\"x\"}");
    request("POST", "/v1/emails/batch", BATCH, (c, p) -> c.emails().sendBatch(p));
    request("GET", "/v1/emails/msg_1", null, (c, p) -> c.emails().get("msg_1"));
    request("GET", "/v1/emails", null, (c, p) -> c.emails().list());
    request("GET", "/v1/emails/events?limit=1000", null, (c, p) -> c.emails().listEvents(map("limit", 1000)));
    request("PATCH", "/v1/emails/msg_1", map("scheduled_at", "2026-11-02T09:00:00Z"), (c, p) -> c.emails().update("msg_1", p));
    request("POST", "/v1/emails/msg_1/cancel", null, (c, p) -> c.emails().cancel("msg_1"));
    request("POST", "/v1/domains", map("domain_name", "acme.com"), (c, p) -> c.domains().create(p));
    request("GET", "/v1/domains", null, (c, p) -> c.domains().list());
    request("GET", "/v1/domains/dom_1", null, (c, p) -> c.domains().get("dom_1"));
    request("POST", "/v1/domains/dom_1/verify", null, (c, p) -> c.domains().verify("dom_1"));
    request("PATCH", "/v1/domains/dom_1", map("open_tracking_enabled", false), (c, p) -> c.domains().update("dom_1", p));
    request("PATCH", "/v1/domains/dom_1", map("inbound_domain", "reply.acme.com"), (c, p) -> c.domains().update("dom_1", p));
    request("DELETE", "/v1/domains/dom_1", null, (c, p) -> c.domains().delete("dom_1"));
    request("POST", "/v1/emails/validate/batch", map("emails", List.of("bob@acme.com")), (c, p) -> c.emails().validateBatch(List.of("bob@acme.com")));
    request("POST", "/v1/emails/msg_1/share", null, (c, p) -> c.emails().share("msg_1"));
    request("GET", "/v1/domains/dom_1/dmarc?days=7", null, (c, p) -> c.domains().getDmarcReport("dom_1", map("days", 7)));
    request("POST", "/v1/emails/validate", map("email", "bob@acme.com"), (c, p) -> c.emails().validate("bob@acme.com"));
    request("POST", "/v1/emails/check", map("subject", "Hi", "html", "<p/>"), (c, p) -> c.emails().check(p));
    request("POST", "/v1/templates", map("name", "Welcome", "subject_template", "Hi {{ name }}"), (c, p) -> c.templates().create(p));
    request("GET", "/v1/templates?limit=5", null, (c, p) -> c.templates().list(map("limit", 5)));
    request("GET", "/v1/templates/tmpl_1", null, (c, p) -> c.templates().get("tmpl_1"));
    request("PATCH", "/v1/templates/tmpl_1", map("html_template", "<p/>"), (c, p) -> c.templates().update("tmpl_1", p));
    request("PATCH", "/v1/templates/tmpl_1", map("variables", List.of("name", map("key", "total", "type", "number", "fallback_value", 0))), (c, p) -> c.templates().update("tmpl_1", p));
    request("PATCH", "/v1/templates/tmpl_1", map("layout_id", "tmpl_2"), (c, p) -> c.templates().update("tmpl_1", p));
    request("POST", "/v1/templates/tmpl_1/publish", null, (c, p) -> c.templates().publish("tmpl_1"));
    request("POST", "/v1/templates/tmpl_1/duplicate", null, (c, p) -> c.templates().duplicate("tmpl_1"));
    request("GET", "/v1/templates/tmpl_1/versions?limit=5", null, (c, p) -> c.templates().listVersions("tmpl_1", map("limit", 5)));
    request("GET", "/v1/templates/tmpl_1/versions/2", null, (c, p) -> c.templates().getVersion("tmpl_1", 2));
    request("POST", "/v1/templates/tmpl_1/versions/2/restore", null, (c, p) -> c.templates().restoreVersion("tmpl_1", 2));
    request("POST", "/v1/templates/tmpl_1/editor-sessions", map("origins", List.of("https://app.acme.com"), "customer", "cus_1"), (c, p) -> c.templates().createEditorSession("tmpl_1", p));
    request("DELETE", "/v1/templates/tmpl_1/editor-sessions/edt_1", null, (c, p) -> c.templates().deleteEditorSession("tmpl_1", "edt_1"));
    request("DELETE", "/v1/templates/tmpl_1", null, (c, p) -> c.templates().delete("tmpl_1"));
    request("POST", "/v1/files", map("filename", "a.pdf", "content_type", "application/pdf", "content", "JVBERi0="), (c, p) -> c.files().upload(p));
    request("GET", "/v1/files", null, (c, p) -> c.files().list());
    request("DELETE", "/v1/files/file_1", null, (c, p) -> c.files().delete("file_1"));
    request("GET", "/v1/suppressions?offset=100", null, (c, p) -> c.suppressions().list(map("offset", 100)));
    request("POST", "/v1/suppressions", map("email_address", "jane@example.com"), (c, p) -> c.suppressions().create(p));
    request("POST", "/v1/suppressions", map("email_address", "jane@example.com", "reason", "unsubscribe", "stream", "newsletter"), (c, p) -> c.suppressions().create(p));
    request("GET", "/v1/suppressions?q=%40acme.com", null, (c, p) -> c.suppressions().list(map("q", "@acme.com")));
    request("DELETE", "/v1/suppressions/sup_1", null, (c, p) -> c.suppressions().delete("sup_1"));
    request("POST", "/v1/webhooks", map("url", "https://acme.com/hook", "subscribed_events", List.of("inbox.email.received", "*")), (c, p) -> c.webhooks().create(p));
    request("POST", "/v1/webhooks", map("url", "https://acme.com/hook", "subscribed_events", List.of("email.bounced")), (c, p) -> c.webhooks().create(p));
    request("GET", "/v1/webhooks", null, (c, p) -> c.webhooks().list());
    request("GET", "/v1/webhooks/wh_1", null, (c, p) -> c.webhooks().get("wh_1"));
    request("PATCH", "/v1/webhooks/wh_1", map("is_active", false), (c, p) -> c.webhooks().update("wh_1", p));
    request("DELETE", "/v1/webhooks/wh_1", null, (c, p) -> c.webhooks().delete("wh_1"));
    request("POST", "/v1/webhooks/wh_1/test", null, (c, p) -> c.webhooks().test("wh_1"));
    request("GET", "/v1/webhooks/events", null, (c, p) -> c.webhooks().listEventTypes());
    request("GET", "/v1/webhooks/deliveries?webhook_id=wh_1", null, (c, p) -> c.webhooks().listDeliveries(map("webhook_id", "wh_1")));
    request("POST", "/v1/webhooks/wh_1/replay-failed", null, (c, p) -> c.webhooks().replayFailed("wh_1"));
    request("POST", "/v1/webhooks/wh_1/rotate-secret", null, (c, p) -> c.webhooks().rotateSecret("wh_1"));
    request("POST", "/v1/webhooks/wh_1/rotate-secret", map("keep_old_hours", 0), (c, p) -> c.webhooks().rotateSecret("wh_1", p));
    request("POST", "/v1/emails/msg_1/resend", null, (c, p) -> c.emails().resend("msg_1"));
    request("POST", "/v1/emails/msg_1/resend", map("to", "jane@example.com"), (c, p) -> c.emails().resend("msg_1", p));
    request("POST", "/v1/webhooks/deliveries/whd_1/replay", null, (c, p) -> c.webhooks().replayDelivery("whd_1"));
    request("GET", "/v1/streams", null, (c, p) -> c.streams().list());
    request("POST", "/v1/streams", map("name", "receipts", "description", "Order receipts"), (c, p) -> c.streams().create(p));
    request("GET", "/v1/streams/receipts", null, (c, p) -> c.streams().get("receipts"));
    request("PATCH", "/v1/streams/receipts", map("description", "Receipts and invoices"), (c, p) -> c.streams().update("receipts", p));
    request("DELETE", "/v1/streams/receipts", null, (c, p) -> c.streams().delete("receipts"));
    request("GET", "/v1/inbound?q=order&limit=10", null, (c, p) -> c.inbound().list(map("q", "order", "limit", 10)));
    request("POST", "/v1/inbound/inb_1/forward", map("to", "jane@example.com"), (c, p) -> c.inbound().forward("inb_1", p));
    request("POST", "/v1/forwarding-rules", map("recipient", "support@reply.acme.com", "forward_to", List.of("team@acme.com")), (c, p) -> c.forwardingRules().create(p));
    request("GET", "/v1/forwarding-rules", null, (c, p) -> c.forwardingRules().list());
    request("GET", "/v1/forwarding-rules/fwd_1", null, (c, p) -> c.forwardingRules().get("fwd_1"));
    request("PATCH", "/v1/forwarding-rules/fwd_1", map("enabled", false), (c, p) -> c.forwardingRules().update("fwd_1", p));
    request("DELETE", "/v1/forwarding-rules/fwd_1", null, (c, p) -> c.forwardingRules().delete("fwd_1"));
    request("GET", "/v1/inbound/inb_1", null, (c, p) -> c.inbound().get("inb_1"));
    request("GET", "/v1/domains/dom_1/connect-link", null, (c, p) -> c.domains().getConnectLink("dom_1"));
    request("GET", "/v1/domains/dom_1/tracking", null, (c, p) -> c.domains().getTracking("dom_1"));
    request("PUT", "/v1/domains/dom_1/tracking", map("subdomain", "links"), (c, p) -> c.domains().setTracking("dom_1", p));
    request("POST", "/v1/domains/dom_1/tracking/verify", null, (c, p) -> c.domains().verifyTracking("dom_1"));
    request("DELETE", "/v1/domains/dom_1/tracking", null, (c, p) -> c.domains().deleteTracking("dom_1"));
    request("GET", "/v1/analytics?from=2026-12-01&to=2026-12-07&tz=Asia%2FJakarta&stream=receipts&domain=acme.com", null, (c, p) -> c.analytics().get(map("from", "2026-12-01", "to", "2026-12-07", "tz", "Asia/Jakarta", "stream", "receipts", "domain", "acme.com")));
    request("GET", "/v1/analytics?days=7", null, (c, p) -> c.analytics().get(map("days", 7)));
    request("POST", "/v1/contacts", CONTACT, (c, p) -> c.contacts().create(p));
    request("GET", "/v1/contacts?q=jane&segment_id=seg_1&limit=10", null, (c, p) -> c.contacts().list(map("q", "jane", "segment_id", "seg_1", "limit", 10)));
    request("GET", "/v1/contacts/jane%40example.com", null, (c, p) -> c.contacts().get("jane@example.com"));
    request("GET", "/v1/contacts/con_1", null, (c, p) -> c.contacts().get("con_1"));
    request("PATCH", "/v1/contacts/con_1", map("properties", map("plan", null)), (c, p) -> c.contacts().update("con_1", p));
    request("DELETE", "/v1/contacts/jane%40example.com", null, (c, p) -> c.contacts().delete("jane@example.com"));
    request("GET", "/v1/contacts/con_1/segments", null, (c, p) -> c.contacts().listSegments("con_1"));
    request("POST", "/v1/contacts/con_1/segments/seg_1", null, (c, p) -> c.contacts().addToSegment("con_1", "seg_1"));
    request("DELETE", "/v1/contacts/con_1/segments/seg_1", null, (c, p) -> c.contacts().removeFromSegment("con_1", "seg_1"));
    request("GET", "/v1/contacts/con_1/topics", null, (c, p) -> c.contacts().listTopics("con_1"));
    request("GET", "/v1/contacts/con_1/consents?limit=5", null, (c, p) -> c.contacts().listConsents("con_1", Map.of("limit", 5)));
    request("PATCH", "/v1/contacts/con_1/topics", map("topics", List.of(map("id", "top_1", "subscription", "opt_out"))), (c, p) -> c.contacts().updateTopics("con_1", p));
    request("GET", "/v1/contacts/imports", null, (c, p) -> c.contacts().listImports());
    request("GET", "/v1/contacts/imports/imp_1", null, (c, p) -> c.contacts().getImport("imp_1"));
    request("POST", "/v1/contact-properties", map("key", "plan", "type", "string", "fallback_value", "free"), (c, p) -> c.contactProperties().create(p));
    request("GET", "/v1/contact-properties", null, (c, p) -> c.contactProperties().list());
    request("GET", "/v1/contact-properties/prop_1", null, (c, p) -> c.contactProperties().get("prop_1"));
    request("PATCH", "/v1/contact-properties/prop_1", map("fallback_value", "starter"), (c, p) -> c.contactProperties().update("prop_1", p));
    request("DELETE", "/v1/contact-properties/prop_1", null, (c, p) -> c.contactProperties().delete("prop_1"));
    request("POST", "/v1/segments/preview", map("conditions", IS_PRO), (c, p) -> c.segments().preview(IS_PRO));
    request("POST", "/v1/segments", map("name", "Customers"), (c, p) -> c.segments().create(p));
    request("GET", "/v1/segments", null, (c, p) -> c.segments().list());
    request("GET", "/v1/segments/seg_1", null, (c, p) -> c.segments().get("seg_1"));
    request("PATCH", "/v1/segments/seg_1", map("name", "Paying customers"), (c, p) -> c.segments().update("seg_1", p));
    request("DELETE", "/v1/segments/seg_1", null, (c, p) -> c.segments().delete("seg_1"));
    request("GET", "/v1/segments/seg_1/contacts?offset=100", null, (c, p) -> c.segments().listContacts("seg_1", map("offset", 100)));
    request("POST", "/v1/topics", TOPIC, (c, p) -> c.topics().create(p));
    request("GET", "/v1/topics", null, (c, p) -> c.topics().list());
    request("GET", "/v1/topics/top_1", null, (c, p) -> c.topics().get("top_1"));
    request("PATCH", "/v1/topics/top_1", map("visibility", "private"), (c, p) -> c.topics().update("top_1", p));
    request("POST", "/v1/forms", map("name", "Newsletter", "segment_ids", List.of("seg_1")), (c, p) -> c.forms().create(p));
    request("GET", "/v1/forms", null, (c, p) -> c.forms().list());
    request("GET", "/v1/forms/frm_1", null, (c, p) -> c.forms().get("frm_1"));
    request("PATCH", "/v1/forms/frm_1", map("status", "paused"), (c, p) -> c.forms().update("frm_1", p));
    request("DELETE", "/v1/forms/frm_1", null, (c, p) -> c.forms().delete("frm_1"));
    request("GET", "/v1/forms/frm_1/submissions?status=pending", null, (c, p) -> c.forms().listSubmissions("frm_1", map("status", "pending")));
    request("DELETE", "/v1/topics/top_1", null, (c, p) -> c.topics().delete("top_1"));
    request("GET", "/v1/marketing/usage", null, (c, p) -> c.marketing().usage());
    request("GET", "/v1/marketing/settings", null, (c, p) -> c.marketing().getSettings());
    request("PUT", "/v1/marketing/settings", map("postal_address", "Jl. Sudirman 1, Jakarta"), (c, p) -> c.marketing().updateSettings(p));
    request("POST", "/v1/broadcasts", BROADCAST, (c, p) -> c.broadcasts().create(p));
    request("GET", "/v1/broadcasts?limit=20", null, (c, p) -> c.broadcasts().list(map("limit", 20)));
    request("GET", "/v1/broadcasts/bc_1", null, (c, p) -> c.broadcasts().get("bc_1"));
    request("PATCH", "/v1/broadcasts/bc_1", map("subject", "Our news"), (c, p) -> c.broadcasts().update("bc_1", p));
    request("DELETE", "/v1/broadcasts/bc_1", null, (c, p) -> c.broadcasts().delete("bc_1"));
    request("POST", "/v1/broadcasts/bc_1/send", null, (c, p) -> c.broadcasts().send("bc_1"));
    request("POST", "/v1/broadcasts/bc_1/send", map("scheduled_at", "2026-12-24T09:00:00+07:00"), (c, p) -> c.broadcasts().send("bc_1", p));
    request("POST", "/v1/broadcasts/bc_1/cancel", null, (c, p) -> c.broadcasts().cancel("bc_1"));
    request("POST", "/v1/broadcasts/bc_1/winner", map("winner", "b"), (c, p) -> c.broadcasts().chooseWinner("bc_1", "b"));
    request("POST", "/v1/broadcasts/bc_1/duplicate", null, (c, p) -> c.broadcasts().duplicate("bc_1"));
    request("POST", "/v1/broadcasts/bc_1/test", map("to", List.of("you@acme.com")), (c, p) -> c.broadcasts().test("bc_1", p));
    request("GET", "/v1/broadcasts/bc_1/recipients?status=bounced", null, (c, p) -> c.broadcasts().listRecipients("bc_1", map("status", "bounced")));
    request("POST", "/v1/automations", AUTOMATION, (c, p) -> c.automations().create(p));
    request("GET", "/v1/automations?status=active", null, (c, p) -> c.automations().list(map("status", "active")));
    request("GET", "/v1/automations/aut_1", null, (c, p) -> c.automations().get("aut_1"));
    request("PATCH", "/v1/automations/aut_1", map("name", "Onboarding"), (c, p) -> c.automations().update("aut_1", p));
    request("DELETE", "/v1/automations/aut_1", null, (c, p) -> c.automations().delete("aut_1"));
    request("POST", "/v1/automations/aut_1/duplicate", null, (c, p) -> c.automations().duplicate("aut_1"));
    request("POST", "/v1/automations/aut_1/activate", null, (c, p) -> c.automations().activate("aut_1"));
    request("POST", "/v1/automations/aut_1/pause", null, (c, p) -> c.automations().pause("aut_1"));
    request("POST", "/v1/automations/aut_1/steps/upgrade/test", map("to", List.of("you@acme.com"), "payload", map("plan", "free")), (c, p) -> c.automations().testStep("aut_1", "upgrade", p));
    request("PATCH", "/v1/automations/aut_1", BRANCHED, (c, p) -> c.automations().update("aut_1", p));
    request("PATCH", "/v1/automations/aut_1", EXITS, (c, p) -> c.automations().update("aut_1", p));
    request("PATCH", "/v1/automations/aut_1", CONTACT_STEPS, (c, p) -> c.automations().update("aut_1", p));
    request("PATCH", "/v1/automations/aut_1", MORE_STEPS, (c, p) -> c.automations().update("aut_1", p));
    request("GET", "/v1/automations/aut_1/runs?status=running%2Cfailed", null, (c, p) -> c.automations().listRuns("aut_1", map("status", "running,failed")));
    request("GET", "/v1/automations/aut_1/runs/run_1", null, (c, p) -> c.automations().getRun("aut_1", "run_1"));
    request("POST", "/v1/automations/aut_1/runs/run_1/cancel", null, (c, p) -> c.automations().cancelRun("aut_1", "run_1"));
    request("POST", "/v1/automations/aut_1/runs/run_1/retry", null, (c, p) -> c.automations().retryRun("aut_1", "run_1"));
    request("POST", "/v1/events/send", map("event", "user.signed_up", "email", "jane@example.com", "payload", map("plan", "pro")), (c, p) -> c.events().send(p));
    request("POST", "/v1/events", map("name", "user.signed_up", "schema", map("plan", "string")), (c, p) -> c.events().create(p));
    request("GET", "/v1/events", null, (c, p) -> c.events().list());
    request("GET", "/v1/events/user.signed_up", null, (c, p) -> c.events().get("user.signed_up"));
    request("PATCH", "/v1/events/evt_1", map("schema", map("plan", "string", "seats", "number")), (c, p) -> c.events().update("evt_1", p));
    request("DELETE", "/v1/events/evt_1", null, (c, p) -> c.events().delete("evt_1"));
    request("POST", "/v1/inboxes", map("email_address", "support@reply.acme.com", "name", "Support", "from_name", "Acme Support"), (c, p) -> c.inboxes().create(p));
    request("GET", "/v1/inboxes", null, (c, p) -> c.inboxes().list());
    request("GET", "/v1/inboxes/support%40reply.acme.com", null, (c, p) -> c.inboxes().get("support@reply.acme.com"));
    request("PATCH", "/v1/inboxes/ibx_1", map("from_name", ""), (c, p) -> c.inboxes().update("ibx_1", p));
    request("DELETE", "/v1/inboxes/ibx_1", null, (c, p) -> c.inboxes().delete("ibx_1"));
    request("POST", "/v1/inboxes/ibx_1/emails", map("to", List.of("jane@example.com"), "subject", "Hello", "text", "Hi"), (c, p) -> c.inboxes().send("ibx_1", p));
    request("GET", "/v1/inboxes/ibx_1/threads?folders=inbox%2Carchive&labels=lbl_1%2Clbl_2&read=false&q=invoice&limit=20", null, (c, p) -> c.inboxes().listThreads("ibx_1", map("folders", "inbox,archive", "labels", "lbl_1,lbl_2", "read", false, "q", "invoice", "limit", 20)));
    request("GET", "/v1/inboxes/ibx_1/threads/search?query=refund&read=true", null, (c, p) -> c.inboxes().searchThreads("ibx_1", map("query", "refund", "read", "true")));
    request("GET", "/v1/inboxes/ibx_1/threads/thr_1", null, (c, p) -> c.inboxes().getThread("ibx_1", "thr_1"));
    request("PATCH", "/v1/inboxes/ibx_1/threads/thr_1", map("folder", "archive", "read", true), (c, p) -> c.inboxes().updateThread("ibx_1", "thr_1", p));
    request("DELETE", "/v1/inboxes/ibx_1/threads/thr_1", null, (c, p) -> c.inboxes().deleteThread("ibx_1", "thr_1"));
    request("GET", "/v1/inboxes/ibx_1/threads/thr_1/emails", null, (c, p) -> c.inboxes().listThreadEmails("ibx_1", "thr_1"));
    request("GET", "/v1/inboxes/ibx_1/threads/thr_1/emails/inb_1", null, (c, p) -> c.inboxes().getThreadEmail("ibx_1", "thr_1", "inb_1"));
    request("POST", "/v1/inboxes/ibx_1/threads/thr_1/emails/inb_1/reply", map("text", "Thanks", "reply_all", true), (c, p) -> c.inboxes().reply("ibx_1", "thr_1", "inb_1", p));
    request("PATCH", "/v1/inboxes/ibx_1/threads/thr_1", map("assignee_email", null), (c, p) -> c.inboxes().updateThread("ibx_1", "thr_1", p));
    request("POST", "/v1/inboxes/ibx_1/threads/thr_1/emails/inb_1/forward", map("to", "finance@acme.com", "text", "FYI"), (c, p) -> c.inboxes().forward("ibx_1", "thr_1", "inb_1", p));
    request("POST", "/v1/inboxes/ibx_1/drafts", map("thread_id", "thr_1", "reply_to_email_id", "inb_1", "text", "On it."), (c, p) -> c.inboxes().createDraft("ibx_1", p));
    request("GET", "/v1/inboxes/ibx_1/drafts?thread_id=thr_1&limit=10", null, (c, p) -> c.inboxes().listDrafts("ibx_1", map("thread_id", "thr_1", "limit", 10)));
    request("GET", "/v1/inboxes/ibx_1/drafts/drf_1", null, (c, p) -> c.inboxes().getDraft("ibx_1", "drf_1"));
    request("PATCH", "/v1/inboxes/ibx_1/drafts/drf_1", map("subject", "Refund"), (c, p) -> c.inboxes().updateDraft("ibx_1", "drf_1", p));
    request("DELETE", "/v1/inboxes/ibx_1/drafts/drf_1", null, (c, p) -> c.inboxes().deleteDraft("ibx_1", "drf_1"));
    request("POST", "/v1/inboxes/ibx_1/drafts/drf_1/send", map("expected_updated_at", "2026-12-23T08:00:00Z"), (c, p) -> c.inboxes().sendDraft("ibx_1", "drf_1", "2026-12-23T08:00:00Z"));
    request("POST", "/v1/inboxes/ibx_1/drafts/drf_1/attachments", map("filename", "a.txt", "content", "aGk="), (c, p) -> c.inboxes().addDraftAttachment("ibx_1", "drf_1", p));
    request("DELETE", "/v1/inboxes/ibx_1/drafts/drf_1/attachments/att_1", null, (c, p) -> c.inboxes().deleteDraftAttachment("ibx_1", "drf_1", "att_1"));
    request("POST", "/v1/inboxes/ibx_1/drafts/drf_1/send", null, (c, p) -> c.inboxes().sendDraft("ibx_1", "drf_1"));
    request("POST", "/v1/inboxes/ibx_1/threads/thr_1/labels", map("labels", List.of("lbl_1")), (c, p) -> c.inboxes().addThreadLabels("ibx_1", "thr_1", p));
    request("PUT", "/v1/inboxes/ibx_1/threads/thr_1/labels", map("labels", List.of()), (c, p) -> c.inboxes().setThreadLabels("ibx_1", "thr_1", p));
    request("DELETE", "/v1/inboxes/ibx_1/threads/thr_1/labels/lbl_1", null, (c, p) -> c.inboxes().removeThreadLabel("ibx_1", "thr_1", "lbl_1"));
    request("GET", "/v1/inboxes/ibx_1/labels", null, (c, p) -> c.inboxes().listLabels("ibx_1"));
    request("POST", "/v1/inboxes/ibx_1/labels", map("name", "Billing", "color", "#2563EB"), (c, p) -> c.inboxes().createLabel("ibx_1", p));
    request("PATCH", "/v1/inboxes/ibx_1/labels/lbl_1", map("name", "Invoices"), (c, p) -> c.inboxes().updateLabel("ibx_1", "lbl_1", p));
    request("DELETE", "/v1/inboxes/ibx_1/labels/lbl_1", null, (c, p) -> c.inboxes().deleteLabel("ibx_1", "lbl_1"));
    request("POST", "/v1/api-keys", KEY, (c, p) -> c.apiKeys().create(p));
    request("GET", "/v1/api-keys?limit=10", null, (c, p) -> c.apiKeys().list(map("limit", 10)));
    request("POST", "/v1/api-keys/key_1/pause", null, (c, p) -> c.apiKeys().pause("key_1"));
    request("POST", "/v1/api-keys/key_1/resume", null, (c, p) -> c.apiKeys().resume("key_1"));
    request("POST", "/v1/api-keys/key_1/revoke", null, (c, p) -> c.apiKeys().revoke("key_1"));
    request("DELETE", "/v1/api-keys/key_1", null, (c, p) -> c.apiKeys().delete("key_1"));
    request("GET", "/v1/credits", null, (c, p) -> c.credits().get());
    request("GET", "/v1/credits?tz=Asia%2FJakarta", null, (c, p) -> c.credits().get(map("tz", "Asia/Jakarta")));
    request("GET", "/v1/credits/ledger?limit=50&offset=50", null, (c, p) -> c.credits().listLedger(map("limit", 50, "offset", 50)));
    request("GET", "/v1/workspaces/usage", null, (c, p) -> c.workspaces().usage());
    request("GET", "/v1/workspaces/audit-log?type=account&limit=50", null, (c, p) -> c.workspaces().listAuditLog(map("type", "account", "limit", 50)));
  }

  /** Every method, and every way to call it, is in this file. */
  static void testEveryMethodIsTested() throws Exception {
    String source = Files.readString(Path.of("src/test/java/com/postilon/Checks.java"));
    List<String> missing = new ArrayList<>();
    for (Method resource : Postilon.class.getDeclaredMethods()) {
      if (!Resource.class.isAssignableFrom(resource.getReturnType())) {
        continue;
      }
      for (Method method : resource.getReturnType().getDeclaredMethods()) {
        String call = resource.getName() + "()." + method.getName() + "(";
        if (Modifier.isPublic(method.getModifiers()) && !source.contains("c." + call) && !source.contains("client." + call)) {
          missing.add(call);
        }
      }
    }
    equal(List.of(), missing);
  }

  static void testSendMakesAJsonRequest() {
    answer(202, "{\"id\":\"msg_1\",\"status\":\"queued\"}");
    JsonObject email = client.emails().send(
        map("from", "Acme <a@acme.com>", "to", "b@example.com", "subject", "Grüße 🎉", "text", "Hi"), "order-1");

    equal("msg_1", email.getString("id"));
    Call call = last();
    equal("POST /v1/emails", call.verb + " " + call.path);
    equal("Bearer ps_test_abc123", call.headers.getFirst("Authorization"));
    equal("application/json", call.headers.getFirst("Content-Type"));
    equal("postilon-java/" + Postilon.VERSION, call.headers.getFirst("User-Agent"));
    equal("order-1", call.headers.getFirst("Idempotency-Key"));
    equal("{\"from\":\"Acme <a@acme.com>\",\"to\":\"b@example.com\",\"subject\":\"Grüße 🎉\",\"text\":\"Hi\"}", call.text());
  }

  static void testFieldsCanBeAnyMapAndTheKeyIsOptional() {
    client.emails().send(Map.of("subject", "Hi"));
    equal("{\"subject\":\"Hi\"}", last().text());
    equal(null, last().headers.getFirst("Idempotency-Key"));
    client.emails().send(Map.of("subject", "Hi"), "");
    equal(null, last().headers.getFirst("Idempotency-Key"));
  }

  static void testIdempotencyKeysAreSent() {
    client.events().send(map("event", "a"), "k1");
    equal("k1", last().headers.getFirst("Idempotency-Key"));
    client.inbound().forward("inb_1", map("to", "a@b.c"), "k2");
    equal("k2", last().headers.getFirst("Idempotency-Key"));
    client.inboxes().send("ibx_1", map("to", "a@b.c"), "k3");
    equal("k3", last().headers.getFirst("Idempotency-Key"));
    client.inboxes().reply("ibx_1", "thr_1", "inb_1", map("text", "a"), "k4");
    equal("k4", last().headers.getFirst("Idempotency-Key"));
    client.inboxes().forward("ibx_1", "thr_1", "inb_1", map("to", "a@b.c"), "k5");
    equal("k5", last().headers.getFirst("Idempotency-Key"));
  }

  static void testSendBatchTakesAListAndAValidationMode() {
    client.emails().sendBatch(
        List.of(Map.of("to", "b@example.com"), Map.of("to", List.of("c@example.com"))), "batch-1", "permissive");
    equal("[{\"to\":\"b@example.com\"},{\"to\":[\"c@example.com\"]}]", last().text());
    equal("batch-1", last().headers.getFirst("Idempotency-Key"));
    equal("permissive", last().headers.getFirst("X-Batch-Validation"));

    client.emails().sendBatch(List.of(Map.of("to", "b@example.com")));
    equal("[{\"to\":\"b@example.com\"}]", last().text());
    equal(null, last().headers.getFirst("Idempotency-Key"));
    equal(null, last().headers.getFirst("X-Batch-Validation"));
  }

  static void testGetHasNoBodyAndLeavesNullOutOfTheQuery() {
    client.emails().list(map("status", "bounced", "q", "jane doe", "stream", null, "limit", 50));
    equal("/v1/emails?status=bounced&q=jane+doe&limit=50", last().path);
    equal("", last().text());
    equal(null, last().headers.getFirst("Content-Type"));
  }

  static void testAPostWithoutFieldsSaysItsBodyIsEmpty() {
    client.emails().cancel("msg_1");
    equal("0", last().headers.getFirst("Content-Length"));
  }

  static void testIdsAreEscapedAndRequired() {
    client.contacts().get("jane+a/b c@example.com");
    equal("/v1/contacts/jane%2Ba%2Fb%20c%40example.com", last().path);
    fails(IllegalArgumentException.class, () -> client.contacts().delete(null));
    fails(IllegalArgumentException.class, () -> client.contacts().delete(""));
    equal(1, calls.size());
  }

  static void testTextAndBytesComeAsTheyAre() {
    String csv = "id,subject\nmsg_1,Grüße\n";
    answer(200, csv);
    equal(csv, client.emails().exportCsv(Map.of("status", "bounced")));
    equal("/v1/emails/export.csv?status=bounced", last().path);
    equal(csv, client.emails().exportCsv());
    equal(csv, client.contacts().exportCsv());
    equal("/v1/contacts/export.csv", last().path);
    equal(csv, client.suppressions().exportCsv());
    equal("/v1/suppressions/export.csv", last().path);
    equal(csv, client.broadcasts().exportRecipientsCsv("bc_1"));
    equal("/v1/broadcasts/bc_1/recipients/export.csv", last().path);
    equal(csv, client.domains().getZoneFile("dom_1"));
    equal("/v1/domains/dom_1/zone-file", last().path);

    byte[] bytes = {0, (byte) 0xFF, '%', 'P', 'D', 'F'};
    answer = bytes;
    equal(true, Arrays.equals(bytes, client.inbound().attachment("inb_1", 0)));
    equal("/v1/inbound/inb_1/attachments/0", last().path);
    equal(true, Arrays.equals(bytes, client.inbound().raw("inb_1")));
    equal("/v1/inbound/inb_1/raw", last().path);
  }

  static void testImportSendsTheCsvAsAFile() {
    String csv = "Email,First name\njané@example.com,Jané\n";
    client.contacts().importCsv(csv.getBytes(StandardCharsets.UTF_8),
        map("column_map", map("email", "Email"), "on_conflict", "skip", "segments", null));

    Call call = last();
    equal("POST /v1/contacts/imports", call.verb + " " + call.path);
    String type = call.headers.getFirst("Content-Type");
    equal(true, type.startsWith("multipart/form-data; boundary=postilon-"));
    String boundary = type.substring(type.indexOf('=') + 1);
    equal("--" + boundary + "\r\nContent-Disposition: form-data; name=\"column_map\"\r\n\r\n{\"email\":\"Email\"}\r\n"
        + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"on_conflict\"\r\n\r\nskip\r\n"
        + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"contacts.csv\"\r\n"
        + "Content-Type: text/csv\r\n\r\n" + csv + "\r\n--" + boundary + "--\r\n", call.text());

    client.contacts().importCsv(new byte[] {'a'});
    equal(false, last().text().contains("column_map"));

    client.suppressions().importCsv(new byte[] {'a'}, map("reason", "hard_bounce"));
    equal("POST /v1/suppressions/import", last().verb + " " + last().path);
    equal(true, last().text().contains("name=\"reason\"\r\n\r\nhard_bounce\r\n"));
    equal(true, last().text().contains("filename=\"suppressions.csv\"\r\nContent-Type: text/csv\r\n\r\na\r\n"));
  }

  static void testTheKeyIsRequiredAndHidden() {
    fails(IllegalArgumentException.class, () -> new Postilon(""));
    fails(IllegalArgumentException.class, () -> new Postilon(null));
    equal(false, client.toString().contains("ps_test_abc123"));
  }

  static void testAnApiErrorHasStatusCodeAndMessage() {
    answerHeaders = Map.of("X-RateLimit-Reset", "1761386404");
    PostilonException error = refused(403, "{\"error\":{\"code\":\"domain_not_verified\",\"message\":\"Domain is not verified.\"}}");
    equal(403, error.getStatus());
    equal("domain_not_verified", error.getCode());
    equal("Domain is not verified.", error.getMessage());
    equal(null, error.getRateLimitReset());
  }

  static void testARateLimitHasItsReset() {
    String body = "{\"error\":{\"code\":\"rate_limit_exceeded\",\"message\":\"Slow down.\"}}";
    equal(null, refused(429, body).getRateLimitReset());
    answerHeaders = Map.of("X-RateLimit-Reset", "soon");
    equal(null, refused(429, body).getRateLimitReset());
    answerHeaders = Map.of("X-RateLimit-Reset", "1761386404");
    equal(Instant.ofEpochSecond(1761386404), refused(429, body).getRateLimitReset());
    equal(null, refused(429, "{\"error\":{\"code\":\"daily_limit_reached\",\"message\":\"x\"}}").getRateLimitReset());
  }

  static void testOtherAnswersGetHttpError() {
    for (String body : List.of("<html>Bad gateway</html>", "", "[]", "{\"error\":\"x\"}")) {
      PostilonException error = refused(502, body);
      equal("502 http_error HTTP 502", error.getStatus() + " " + error.getCode() + " " + error.getMessage());
    }
    equal("HTTP 404", refused(404, "{\"error\":{\"code\":\"not_found\",\"message\":\"\"}}").getMessage());
    equal("http_error", refused(200, "<html>Welcome</html>").getCode());
    answerHeaders = Map.of("Location", url + "/elsewhere");
    equal(302, refused(302, "").getStatus());
  }

  static void testNetworkFailuresAreIoErrors() throws IOException {
    int port;
    try (ServerSocket silent = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
      port = silent.getLocalPort();
      Postilon slow = new Postilon("ps_test_x", "http://127.0.0.1:" + port, Duration.ofMillis(200));
      equal(true, fails(UncheckedIOException.class, () -> slow.emails().get("msg_1")).getCause() instanceof HttpTimeoutException);
    }
    Postilon closed = new Postilon("ps_test_x", "http://127.0.0.1:" + port, Duration.ofSeconds(5));
    equal(true, fails(UncheckedIOException.class, () -> closed.emails().get("msg_1")).getCause() instanceof ConnectException);
  }

  static void testAnInterruptedThreadStaysInterrupted() {
    Thread.currentThread().interrupt();
    fails(UncheckedIOException.class, () -> client.emails().get("msg_1"));
    equal(true, Thread.interrupted());
  }

  static void testJsonIsRead() {
    JsonObject json = JsonObject.parse(" { \"s\" : \"a\\\"\\\\\\/\\b\\f\\n\\r\\t\\u00fc\\ud83c\\udf89🎉\" , \"n\":[0,-12,1.5,2e3,123456789012345678901],"
        + "\"b\":true,\"f\":false,\"z\":null,\"o\":{\"x\":{}},\"l\":[{\"id\":\"1\"},{\"id\":\"2\"}],\"e\":[] } ");
    equal("a\"\\/\b\f\n\r\tü🎉🎉", json.getString("s"));
    equal(List.of(0L, -12L, 1.5, 2000.0, 123456789012345678901.0), json.get("n"));
    equal(true, json.getBoolean("b"));
    equal(false, json.getBoolean("f"));
    equal(false, json.getBoolean("missing"));
    equal(true, json.containsKey("z"));
    equal(null, json.getString("z"));
    equal(0L, json.getLong("z"));
    equal(new JsonObject(), json.getObject("o").getObject("x"));
    equal("2", json.getObjects("l").get(1).getString("id"));
    equal(List.of(), json.getObjects("e"));
    equal(List.of(), json.getObjects("z"));
    equal(7L, JsonObject.parse("{\"total\":7}").getLong("total"));

    for (String invalid : List.of("", "{", "[]", "1", "{\"a\"}", "{\"a\":}", "{\"a\":1,}", "{\"a\":01}", "{\"a\":1} x", "{\"a\":[1 2]}",
        "{\"a\":\"\\x\"}", "{\"a\":\"\\u12g4\"}", "{\"a\":\"", "{\"a\":\"\\", "{\"a\":tru}", "{\"a\":-}", "{a:1}", "{\"a\":[1,]}")) {
      fails(IllegalArgumentException.class, () -> JsonObject.parse(invalid));
    }
  }

  static void testJsonIsWritten() {
    equal("{\"s\":\"a\\\"\\\\\\u000a\\u0001/ü🎉\",\"n\":[1,2.5,3],\"b\":false,\"z\":null,\"m\":{},\"l\":[]}",
        map("s", "a\"\\\n\u0001/ü🎉", "n", List.of(1, 2.5, 3L), "b", false, "z", null, "m", Map.of(), "l", List.of()).toString());
    equal("{\"scheduled_at\":\"2026-12-24T02:00:00Z\",\"content\":\"JVBERi0=\"}",
        map("scheduled_at", Instant.parse("2026-12-24T02:00:00Z"), "content", "%PDF-".getBytes(StandardCharsets.US_ASCII)).toString());
    fails(IllegalArgumentException.class, () -> map("n", Double.NaN).toString());
    fails(IllegalArgumentException.class, () -> map("n", Float.POSITIVE_INFINITY).toString());
    fails(IllegalArgumentException.class, () -> map("o", new Object()).toString());
  }

  static final String SECRET = "whsec_test_fixture_secret";
  static final byte[] BODY = "{\"id\":\"evt_1\",\"type\":\"email.delivered\"}".getBytes(StandardCharsets.UTF_8);

  /** Signed by the Postilon API server itself. */
  static void testTheServersSignatureIsAccepted() {
    byte[] body = "{\"id\":\"evt_2bC5dE8fG1hJ4kL7mN0p\",\"type\":\"email.delivered\",\"data\":{\"subject\":\"Grüße – 🎉\"}}".getBytes(StandardCharsets.UTF_8);
    String header = "t=1761386403,v1=7aed1efef187a50bfc3f2cc7d81ec15fe66f294727a58336826aa6878d7b96f6";
    equal(true, Webhook.verifySignature(body, header, SECRET, Duration.ofDays(36500)));
    equal(false, Webhook.verifySignature(body, header, SECRET));
  }

  static void testSignaturesAreChecked() throws Exception {
    long now = Instant.now().getEpochSecond();
    String header = sign(BODY, SECRET, now);
    equal(true, client.webhooks().verifySignature(BODY, header, SECRET));
    equal(false, Webhook.verifySignature("{}".getBytes(StandardCharsets.UTF_8), header, SECRET));
    equal(false, Webhook.verifySignature(BODY, sign(BODY, "whsec_other", now), SECRET));
    equal(false, Webhook.verifySignature(BODY, header, ""));
    equal(false, Webhook.verifySignature(BODY, header, null));
    equal(false, Webhook.verifySignature(null, header, SECRET));

    equal(false, Webhook.verifySignature(BODY, sign(BODY, SECRET, now - 310), SECRET));
    equal(false, Webhook.verifySignature(BODY, sign(BODY, SECRET, now + 310), SECRET));
    equal(true, Webhook.verifySignature(BODY, sign(BODY, SECRET, now - 290), SECRET));
    equal(false, Webhook.verifySignature(BODY, sign(BODY, SECRET, now - 290), SECRET, Duration.ofMinutes(1)));

    String t = header.split(",")[0];
    String v1 = header.split(",")[1];
    for (String malformed : Arrays.asList(null, "", "garbage", "t", "v1", ",", t, v1, "t=," + v1, "t=abc," + v1, "t=-1," + v1,
        "t=99999999999999999999," + v1, t + ",v1=abcd", t + "," + v1 + "00", t + ",v1=" + "z".repeat(64), t + "," + v1.replace("v1", "v0"))) {
      equal(false, Webhook.verifySignature(BODY, malformed, SECRET));
    }
    equal(true, Webhook.verifySignature(BODY, " " + t + " , " + v1 + " ", SECRET));
    equal(true, Webhook.verifySignature(BODY, t + ",v1=" + "0".repeat(64) + "," + v1, SECRET));
    equal(true, Webhook.verifySignature(BODY, t + ",v1=" + v1.substring(3).toUpperCase(), SECRET));
  }

  static void testTheVersionIsThePackages() throws IOException {
    equal(true, Files.readString(Path.of("pom.xml")).contains("<version>" + Postilon.VERSION + "</version>"));
  }

  static String sign(byte[] body, String secret, long time) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    mac.update((time + ".").getBytes(StandardCharsets.UTF_8));
    StringBuilder hex = new StringBuilder();
    for (byte b : mac.doFinal(body)) {
      hex.append(String.format("%02x", b));
    }
    return "t=" + time + ",v1=" + hex;
  }

  static void request(String verb, String path, JsonObject body, BiFunction<Postilon, JsonObject, JsonObject> method) {
    equal("x", method.apply(client, body).getString("object"));
    equal(verb + " " + path, last().verb + " " + last().path);
    equal(body == null ? "" : body.toString(), last().text());
  }

  static PostilonException refused(int code, String body) {
    status = code;
    answer = body.getBytes(StandardCharsets.UTF_8);
    return fails(PostilonException.class, () -> client.emails().get("msg_1"));
  }

  static void answer(int code, String body) {
    status = code;
    answer = body.getBytes(StandardCharsets.UTF_8);
    answerHeaders = Map.of();
  }

  static Call last() {
    return calls.get(calls.size() - 1);
  }

  static JsonObject map(Object... fields) {
    JsonObject map = new JsonObject();
    for (int i = 0; i < fields.length; i += 2) {
      map.with((String) fields[i], fields[i + 1]);
    }
    return map;
  }

  static void equal(Object expected, Object actual) {
    if (!Objects.equals(expected, actual)) {
      throw new AssertionError("expected " + expected + "\n but got " + actual);
    }
  }

  static <E extends Exception> E fails(Class<E> type, Runnable code) {
    try {
      code.run();
    } catch (Exception e) {
      if (type.isInstance(e)) {
        return type.cast(e);
      }
      throw new AssertionError("expected " + type.getName(), e);
    }
    throw new AssertionError("expected " + type.getName());
  }
}
