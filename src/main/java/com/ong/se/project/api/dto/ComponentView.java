// DTO ComponentView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.math.BigDecimal; import java.util.UUID;
public record ComponentView(UUID id, UUID projectId, String code, String name, String description, int sortOrder,
		UUID axisId, BigDecimal budget) {}
