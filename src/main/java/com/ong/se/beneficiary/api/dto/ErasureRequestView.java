// DTO applicatif effacement (A1.7 MVP).
package com.ong.se.beneficiary.api.dto;
import java.time.Instant; import java.util.UUID;
public record ErasureRequestView(UUID id, String subjectType, UUID subjectId, String reason, String status, UUID requestedBy, Instant requestedAt, UUID approvedBy, Instant approvedAt, UUID executedBy, Instant executedAt, String resultNote) {}
