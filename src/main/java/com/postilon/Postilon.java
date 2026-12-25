package com.postilon;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Client for the Postilon API. Fields have the API's own names, given as a {@link Map} or a
 * {@link JsonObject}, and methods return the JSON answer as a {@link JsonObject}. An error answered by
 * the API is thrown as a {@link PostilonException}, a network failure as an
 * {@link UncheckedIOException}. Make one client and share it between threads.
 *
 * <pre>{@code
 * Postilon postilon = new Postilon(System.getenv("POSTILON_API_KEY"));
 * postilon.emails().send(Map.of(
 *     "from", "hello@acme.com", "to", "jane@example.com", "subject", "Hi", "text", "Hello"));
 * }</pre>
 */
public final class Postilon {
  /** This library's version. */
  public static final String VERSION = "1.2.0";
  /** The API's address. */
  public static final String DEFAULT_BASE_URL = "https://api.postilon.com";

  private final String apiKey;
  private final String baseUrl;
  private final Duration timeout;
  private final HttpClient http;

  private final Analytics analytics = new Analytics(this);
  private final ApiKeys apiKeys = new ApiKeys(this);
  private final Automations automations = new Automations(this);
  private final Broadcasts broadcasts = new Broadcasts(this);
  private final ContactProperties contactProperties = new ContactProperties(this);
  private final Contacts contacts = new Contacts(this);
  private final Credits credits = new Credits(this);
  private final Domains domains = new Domains(this);
  private final Emails emails = new Emails(this);
  private final Events events = new Events(this);
  private final UploadedFiles files = new UploadedFiles(this);
  private final Forms forms = new Forms(this);
  private final ForwardingRules forwardingRules = new ForwardingRules(this);
  private final Inbound inbound = new Inbound(this);
  private final Inboxes inboxes = new Inboxes(this);
  private final Marketing marketing = new Marketing(this);
  private final Segments segments = new Segments(this);
  private final Streams streams = new Streams(this);
  private final Suppressions suppressions = new Suppressions(this);
  private final Templates templates = new Templates(this);
  private final Topics topics = new Topics(this);
  private final Webhooks webhooks = new Webhooks(this);
  private final Workspaces workspaces = new Workspaces(this);

  /** A client with a {@code ps_live_…} or {@code ps_test_…} key and a timeout of 30 seconds. */
  public Postilon(String apiKey) {
    this(apiKey, DEFAULT_BASE_URL, Duration.ofSeconds(30));
  }

  /** A client for another API address. {@code timeout} is for connecting, and for the answer to begin. */
  public Postilon(String apiKey, String baseUrl, Duration timeout) {
    if (apiKey == null || apiKey.isBlank()) {
      throw new IllegalArgumentException("Postilon: an API key is required (ps_live_… or ps_test_…).");
    }
    this.apiKey = apiKey;
    this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    this.timeout = timeout;
    this.http = HttpClient.newBuilder().connectTimeout(timeout).build();
  }

  public Analytics analytics() {
    return analytics;
  }

  public ApiKeys apiKeys() {
    return apiKeys;
  }

  public Automations automations() {
    return automations;
  }

  public Broadcasts broadcasts() {
    return broadcasts;
  }

  public ContactProperties contactProperties() {
    return contactProperties;
  }

  public Contacts contacts() {
    return contacts;
  }

  public Credits credits() {
    return credits;
  }

  public Domains domains() {
    return domains;
  }

  public Emails emails() {
    return emails;
  }

  public Events events() {
    return events;
  }

  public UploadedFiles files() {
    return files;
  }

  public Forms forms() {
    return forms;
  }

  public ForwardingRules forwardingRules() {
    return forwardingRules;
  }

  public Inbound inbound() {
    return inbound;
  }

  public Inboxes inboxes() {
    return inboxes;
  }

  public Marketing marketing() {
    return marketing;
  }

  public Segments segments() {
    return segments;
  }

  public Streams streams() {
    return streams;
  }

  public Suppressions suppressions() {
    return suppressions;
  }

  public Templates templates() {
    return templates;
  }

  public Topics topics() {
    return topics;
  }

  public Webhooks webhooks() {
    return webhooks;
  }

  public Workspaces workspaces() {
    return workspaces;
  }

  JsonObject json(String verb, String path, Object body, String idempotencyKey) {
    HttpRequest.Builder request = request(path, null);
    if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
      request.header("Idempotency-Key", idempotencyKey);
    }
    return object(send(withJson(request, verb, body)));
  }

  JsonObject batch(Object body, String idempotencyKey, String batchValidation) {
    HttpRequest.Builder request = request("/v1/emails/batch", null);
    if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
      request.header("Idempotency-Key", idempotencyKey);
    }
    if (batchValidation != null) {
      request.header("X-Batch-Validation", batchValidation);
    }
    return object(send(withJson(request, "POST", body)));
  }

  JsonObject upload(String path, byte[] body, String contentType) {
    return object(send(request(path, null).header("Content-Type", contentType)
        .POST(HttpRequest.BodyPublishers.ofByteArray(body))));
  }

  JsonObject fetch(String path, Map<String, ?> query) {
    return object(send(request(path, query)));
  }

  byte[] download(String path, Map<String, ?> query) {
    return send(request(path, query)).body();
  }

  private HttpRequest.Builder request(String path, Map<String, ?> query) {
    StringJoiner pairs = new StringJoiner("&", "?", "").setEmptyValue("");
    if (query != null) {
      query.forEach((name, value) -> {
        if (value != null) {
          pairs.add(encode(name) + "=" + encode(value.toString()));
        }
      });
    }
    return HttpRequest.newBuilder(URI.create(baseUrl + path + pairs))
        .timeout(timeout)
        .header("Authorization", "Bearer " + apiKey)
        .header("Accept", "application/json")
        .header("User-Agent", "postilon-java/" + VERSION);
  }

  private static HttpRequest.Builder withJson(HttpRequest.Builder request, String verb, Object body) {
    if (body == null) {
      return request.method(verb, HttpRequest.BodyPublishers.noBody());
    }
    return request.header("Content-Type", "application/json")
        .method(verb, HttpRequest.BodyPublishers.ofString(Json.write(body)));
  }

  private HttpResponse<byte[]> send(HttpRequest.Builder request) {
    HttpResponse<byte[]> response;
    try {
      response = http.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new UncheckedIOException(new InterruptedIOException("Interrupted while waiting for Postilon"));
    }
    if (response.statusCode() / 100 != 2) {
      throw PostilonException.from(response);
    }
    return response;
  }

  private static JsonObject object(HttpResponse<byte[]> response) {
    try {
      return JsonObject.parse(new String(response.body(), StandardCharsets.UTF_8));
    } catch (IllegalArgumentException e) {
      throw new PostilonException(response.statusCode(), "http_error", "The answer is not a JSON object", null);
    }
  }

  static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }
}
