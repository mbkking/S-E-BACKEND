// DTO UpdateObjectiveRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import jakarta.validation.constraints.Size;
public record UpdateObjectiveRequest(String type, @Size(max=5000) String text, Integer sortOrder) {}
