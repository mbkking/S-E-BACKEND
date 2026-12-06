// DTO MitigationProgressRequest du module M9.
package com.ong.se.risk.api.dto;
import java.util.UUID;
public record MitigationProgressRequest(String progressComment, UUID evidenceDocumentId, String status, Integer progress) {}
