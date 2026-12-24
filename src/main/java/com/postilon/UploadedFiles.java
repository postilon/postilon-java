package com.postilon;

import java.util.Map;

/** Files to attach to many emails. */
public final class UploadedFiles extends Resource {
  UploadedFiles(Postilon client) {
    super(client);
  }

  /**
   * Uploads an attachment to reuse in many emails as {@code "file_id": …}. {@code content} is the
   * file in Base64, such as {@code Base64.strict_encode64(File.binread(path))}.
   */
  public JsonObject upload(Map<String, ?> params) {
    return call("POST", "/v1/files", params);
  }

  /** Like {@link #list(Map)}, with the defaults. */
  public JsonObject list() {
    return fetch("/v1/files", null);
  }

  /** Takes {@code limit} and {@code offset}. */
  public JsonObject list(Map<String, ?> params) {
    return fetch("/v1/files", params);
  }

  public JsonObject delete(String fileId) {
    return call("DELETE", "/v1/files/" + id(fileId), null);
  }
}
