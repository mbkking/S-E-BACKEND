// DTO ProjectMetadataView du module M1 : metadonnees minimales pour l'administration des affectations.
package com.ong.se.project.api.dto;

import java.util.UUID;

import com.ong.se.project.domain.ProjectRef;

/**
 * Vue strictement minimale d'un projet (B-09). Elle ne doit jamais contenir de
 * budget, de description, d'objectifs, de zones, d'equipe ni aucune donnee
 * metier : uniquement de quoi identifier un projet lors d'une affectation.
 */
public record ProjectMetadataView(UUID id, String code, String name, String status, boolean active) {

	public static ProjectMetadataView from(ProjectRef project) {
		return new ProjectMetadataView(project.getId(), project.getCode(), project.getName(),
				project.getStatus() == null ? null : project.getStatus().name(), project.isActive());
	}
}
