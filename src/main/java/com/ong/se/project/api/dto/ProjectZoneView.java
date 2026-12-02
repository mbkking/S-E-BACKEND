// DTO ProjectZoneView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.util.UUID;
public record ProjectZoneView(UUID id, UUID regionId, UUID departmentId, UUID communeId, UUID villageId) {}
