// DTO d'un noeud de la structure projet (axe, composante ou sous-composante).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Vue plate et hierarchisee de la structure projet : un axe a {@code level=AXIS}
 * (aucun parent), une composante {@code level=COMPONENT} (parent = axe facultatif),
 * une sous-composante {@code level=SUBCOMPONENT} (parent = composante).
 * {@code budget} est l'enveloppe prevue du noeud ; les axes n'en portent pas et
 * renvoient zero.
 */
public record ProjectStructureNodeView(
		UUID id,
		String level,
		UUID parentId,
		String code,
		String name,
		String description,
		int sortOrder,
		BigDecimal budget
) {
}
