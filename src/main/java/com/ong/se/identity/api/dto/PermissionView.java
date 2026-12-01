// Classe Java PermissionView du backend S&E.
package com.ong.se.identity.api.dto;

public record PermissionView(String code, String resource, String action, String description) {
}
