// Classe Java RoleListItem du backend S&E.
package com.ong.se.identity.api.dto;

import java.util.UUID;

public record RoleListItem(UUID id, String code, String name, String description, boolean system) {
}
