// DTO de creation ou modification d'un secteur d'intervention (B26).
package com.ong.se.project.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SectorRequest(
		@NotBlank @Size(max = 50) String code,
		@NotBlank @Size(max = 200) String name,
		@Size(max = 5000) String description,
		Boolean active
) {
}
