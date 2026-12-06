// DTO CloseCorrectiveActionRequest du module M5.
package com.ong.se.execution.api.dto;

import java.util.List; import java.util.UUID;
public record CloseCorrectiveActionRequest(String comment, String verificationComment, List<UUID> evidenceDocumentIds) {}
