// DTO UpdateComponentRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.math.BigDecimal; import java.util.UUID;
import jakarta.validation.constraints.Size;
public record UpdateComponentRequest(@Size(max=50) String code, @Size(max=200) String name, @Size(max=5000) String description, Integer sortOrder, UUID axisId, BigDecimal budget,
		/** B52 : true pour detacher la composante de son axe (axisId absent est ignore). */
		Boolean detachAxis) {}
