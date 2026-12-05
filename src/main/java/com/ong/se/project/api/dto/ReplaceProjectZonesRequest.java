// DTO ReplaceProjectZonesRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.util.List;

import jakarta.validation.Valid;

public record ReplaceProjectZonesRequest(List<@Valid ProjectZoneInput> zones) {
}
