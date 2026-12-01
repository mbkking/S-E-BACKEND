package com.ong.se.identity.api.dto;

/**
 * Permission du catalogue (E6, U-08) : lecture seule, seedée par migration
 * (B-07).
 *
 * @param code        code stable {@code ressource:action}
 * @param resource    ressource du socle
 * @param action      action
 * @param description description
 */
public record PermissionView(String code, String resource, String action, String description) {
}
