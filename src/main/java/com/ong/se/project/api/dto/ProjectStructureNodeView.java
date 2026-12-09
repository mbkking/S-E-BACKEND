// DTO d'un noeud de la structure projet (composante ou sous-composante).
package com.ong.se.project.api.dto;

import java.util.UUID;

/**
 * Vue plate et hierarchisee de la structure projet : une composante a
 * {@code level=COMPONENT} et aucun parent, une sous-composante a
 * {@code level=SUBCOMPONENT} et le parent porte l'identifiant de sa composante.
 */
public record ProjectStructureNodeView(
		UUID id,
		String level,
		UUID parentId,
		String code,
		String name,
		String description,
		int sortOrder
) {
}
