// Classe Java PermissionGroup du backend S&E.
package com.ong.se.identity.api.dto;

import java.util.List;

public record PermissionGroup(String resource, List<PermissionView> permissions) {
}
