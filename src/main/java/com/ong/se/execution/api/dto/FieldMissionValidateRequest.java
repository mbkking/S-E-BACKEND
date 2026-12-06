// DTO FieldMissionValidateRequest du module M5.
package com.ong.se.execution.api.dto;

import java.util.List;
import java.util.UUID;

public record FieldMissionValidateRequest(String comment, List<UUID> evidenceDocumentIds) {}
