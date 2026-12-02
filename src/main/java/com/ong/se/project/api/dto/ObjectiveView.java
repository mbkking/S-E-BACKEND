// DTO ObjectiveView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.util.UUID;
public record ObjectiveView(UUID id, String type, String text, int sortOrder) {}
