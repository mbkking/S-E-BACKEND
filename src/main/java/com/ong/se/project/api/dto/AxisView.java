// DTO AxisView du module M1 Projets et programmes (B23).
package com.ong.se.project.api.dto;

import java.util.UUID;

public record AxisView(UUID id, UUID projectId, String code, String name, String description, int sortOrder) {
}
