package com.ong.se.common.security;

import java.util.UUID;

/**
 * Garde de périmètre (cadrage §5.2, ADR-0003, U-09, B-12) : vérifie qu'une
 * affectation de rôle de l'utilisateur couvre la ressource ciblée.
 *
 * <p>Implémenté côté feature {@code identity}. <strong>Refus par défaut</strong>
 * : sans affectation couvrant la cible, le contrôle échoue.</p>
 *
 * <p>Règle 403/404 (B-12) : le périmètre manquant est toujours un <strong>404
 * « Ressource hors périmètre »</strong>, identique pour une ressource
 * inexistante — on ne révèle jamais l'existence d'une ressource située hors du
 * périmètre de l'appelant. Le 403 reste réservé au droit manquant sur une
 * ressource connue (contrôle de permission via
 * {@code @PreAuthorize}/{@link PermissionEvaluator}).</p>
 */
public interface ScopeGuard {

	/** @throws com.ong.se.common.error.NotFoundException si l'organisation est hors périmètre ou inconnue */
	void requireOrganization(UUID userId, UUID organizationId);

	/** @throws com.ong.se.common.error.NotFoundException si le projet est hors périmètre ou inconnu */
	void requireProject(UUID userId, UUID projectId);

	/** @throws com.ong.se.common.error.NotFoundException si la zone est hors périmètre ou inconnue */
	void requireZone(UUID userId, ZoneScope zone);
}
