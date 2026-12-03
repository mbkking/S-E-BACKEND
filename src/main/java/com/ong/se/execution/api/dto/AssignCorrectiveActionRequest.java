// DTO AssignCorrectiveActionRequest du module M5.
package com.ong.se.execution.api.dto;
import java.util.UUID; import jakarta.validation.constraints.NotNull;
public record AssignCorrectiveActionRequest(@NotNull UUID ownerId) {}
