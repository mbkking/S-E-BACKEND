// DTO LinkCorrectiveActionRequest du module M9.
package com.ong.se.risk.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;
public record LinkCorrectiveActionRequest(@NotNull UUID correctiveActionId) {}
