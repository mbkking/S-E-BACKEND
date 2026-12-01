// Classe Java ReplaceRolePermissionsRequest du backend S&E.
package com.ong.se.identity.api.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReplaceRolePermissionsRequest(
		@NotNull @Size(max = 200) List<@NotBlank String> permissionCodes) {
}
