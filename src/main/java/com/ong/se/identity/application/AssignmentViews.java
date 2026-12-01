package com.ong.se.identity.application;

import java.util.UUID;

import com.ong.se.identity.api.dto.AssignmentView;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.organization.domain.Organization;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;

/**
 * Projection technique d'une affectation vers {@link AssignmentView} (E6) et
 * extraction d'identifiant pour les comparaisons de périmètre. Aucune règle
 * métier : uniquement la traduction entité → DTO.
 */
final class AssignmentViews {

	private AssignmentViews() {
	}

	static AssignmentView of(UserRoleAssignment assignment) {
		return new AssignmentView(assignment.getId(), assignment.getRole().getId(), assignment.getRole().getCode(),
				assignment.getRole().getName(), idOf(assignment.getOrganization()), idOf(assignment.getProject()),
				idOf(assignment.getRegion()), idOf(assignment.getDepartment()), idOf(assignment.getCommune()),
				idOf(assignment.getVillage()), assignment.getAssignedAt());
	}

	/** @return l'identifiant de l'entité de périmètre, ou {@code null} si absente */
	static UUID idOf(Object entity) {
		if (entity == null) {
			return null;
		}
		if (entity instanceof Organization organization) {
			return organization.getId();
		}
		if (entity instanceof ProjectRef project) {
			return project.getId();
		}
		if (entity instanceof Region region) {
			return region.getId();
		}
		if (entity instanceof Department department) {
			return department.getId();
		}
		if (entity instanceof Commune commune) {
			return commune.getId();
		}
		if (entity instanceof Village village) {
			return village.getId();
		}
		throw new IllegalArgumentException("Entité de périmètre inattendue : " + entity.getClass().getName());
	}
}
