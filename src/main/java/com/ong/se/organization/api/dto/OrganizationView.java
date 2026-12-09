// DTO de l'organisation courante exposee au client.
package com.ong.se.organization.api.dto;

import java.util.UUID;

public record OrganizationView(UUID id, String code, String name) {
}
