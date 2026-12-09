// DTO SubcomponentView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.math.BigDecimal; import java.util.UUID;
public record SubcomponentView(UUID id, UUID componentId, String code, String name, String description, int sortOrder,
		BigDecimal budget) {}
