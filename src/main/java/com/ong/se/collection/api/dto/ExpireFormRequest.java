// DTO ExpireFormRequest du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant;
import jakarta.validation.constraints.NotNull;
public record ExpireFormRequest(@NotNull Instant expiresAt, String reason) {}
