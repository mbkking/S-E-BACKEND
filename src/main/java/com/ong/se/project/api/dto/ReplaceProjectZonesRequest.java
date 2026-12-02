// DTO ReplaceProjectZonesRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.util.List; import java.util.UUID;
import jakarta.validation.Valid;
public record ReplaceProjectZonesRequest(List<@Valid ZoneInput> zones) {
 public record ZoneInput(UUID regionId, UUID departmentId, UUID communeId, UUID villageId) {}
}
