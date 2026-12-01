// Classe Java CreateRoleRequest du backend S&E.
package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRoleRequest(
		@NotBlank @Size(max = 40) String code,
		@NotBlank @Size(max = 100) String name,
		@Size(max = 500) String description) {
}
