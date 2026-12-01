// Classe Java RoleDetail du backend S&E.
package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RoleDetail(UUID id, String code, String name, String description, boolean system,
		List<String> permissions, Instant createdAt, long version) {
}
