// DTO SettingView du module M11.
package com.ong.se.transversal.api.dto;
import java.time.Instant;
public record SettingView(String key, Object value, Instant updatedAt) {}
