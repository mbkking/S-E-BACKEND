// DTO UpdateCorrectiveActionRequest du module M5.
package com.ong.se.execution.api.dto;
import java.time.LocalDate; import java.util.UUID;
public record UpdateCorrectiveActionRequest(String reason, String actionDescription, UUID ownerId, LocalDate dueDate, String priority, String status) {}
