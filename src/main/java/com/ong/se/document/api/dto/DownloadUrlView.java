// DTO DownloadUrlView du module M10.
package com.ong.se.document.api.dto;
import java.time.Instant;
public record DownloadUrlView(String url, Instant expiresAt) {}
