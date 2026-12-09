// DTO UpdateAxisRequest du module M1 Projets et programmes (B23).
package com.ong.se.project.api.dto;

import jakarta.validation.constraints.Size;

public record UpdateAxisRequest(@Size(max = 50) String code, @Size(max = 200) String name,
		@Size(max = 5000) String description, Integer sortOrder) {
}
