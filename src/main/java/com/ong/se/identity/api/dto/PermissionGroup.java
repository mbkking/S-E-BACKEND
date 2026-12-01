package com.ong.se.identity.api.dto;

import java.util.List;

/**
 * Regroupement du catalogue des permissions par ressource (E6, U-08).
 *
 * @param resource    ressource du socle
 * @param permissions permissions de la ressource, triées par code
 */
public record PermissionGroup(String resource, List<PermissionView> permissions) {
}
