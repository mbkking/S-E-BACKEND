// DTO UpdateResultRequest du module M2.
package com.ong.se.logframe.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.Size;
public record UpdateResultRequest(String level, @Size(max=50) String code, @Size(max=500) String title, @Size(max=5000) String description, UUID parentResultId, Integer sortOrder) {}
