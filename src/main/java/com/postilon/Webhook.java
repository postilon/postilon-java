package com.postilon;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Checks that a webhook request comes from Postilon. */
public final class Webhook {
  private Webhook() {}

  /** Like {@link #verifySignature(byte[], String, String, Duration)}, with a tolerance of 5 minutes. */
  public static boolean verifySignature(byte[] rawBody, String header, String secret) {
    return verifySignature(rawBody, header, secret, Duration.ofMinutes(5));
  }

  /**
   * Checks the {@code X-Postilon-Signature} header of a webhook request, {@code t=<unix>,v1=<hex>},
   * where {@code v1} is the HMAC-SHA256 of {@code "<t>.<raw body>"} keyed with the endpoint's signing
   * secret. Pass the body exactly as received, before any JSON parsing. Returns false, never throws, for
   * a missing or malformed header, a wrong signature or a timestamp further than {@code tolerance} from
   * now.
   */
  public static boolean verifySignature(byte[] rawBody, String header, String secret, Duration tolerance) {
    if (rawBody == null || header == null || secret == null || secret.isEmpty()) {
      return false;
    }
    String timestamp = "";
    for (String part : header.split(",")) {
      if (part.strip().startsWith("t=")) {
        timestamp = part.strip().substring(2);
      }
    }
    if (!timestamp.matches("[0-9]{1,18}")
        || Math.abs(Instant.now().getEpochSecond() - Long.parseLong(timestamp)) > tolerance.getSeconds()) {
      return false;
    }
    byte[] expected = hex(hmac(secret, timestamp + ".", rawBody)).getBytes(StandardCharsets.US_ASCII);
    boolean valid = false;
    for (String part : header.split(",")) {
      if (part.strip().startsWith("v1=")) {
        String signature = part.strip().substring(3).toLowerCase(Locale.ROOT);
        valid |= MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.UTF_8));
      }
    }
    return valid;
  }

  private static byte[] hmac(String secret, String prefix, byte[] body) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      mac.update(prefix.getBytes(StandardCharsets.UTF_8));
      return mac.doFinal(body);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(e); // every Java has HmacSHA256
    }
  }

  private static String hex(byte[] bytes) {
    StringBuilder out = new StringBuilder();
    for (byte b : bytes) {
      out.append(String.format("%02x", b));
    }
    return out.toString();
  }
}
