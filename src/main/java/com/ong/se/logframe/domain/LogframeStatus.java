// Enum LogframeStatus du module M2.
package com.ong.se.logframe.domain;

/**
 * Cycle de vie d'une version de cadre logique.
 *
 * <p>DRAFT : saisie/modification libre. SUBMITTED : soumis, en attente de
 * validation. VALIDATED : valide, pret a publier. PUBLISHED : fige et
 * immuable ; une nouvelle version doit etre creee par copie.</p>
 */
public enum LogframeStatus {
	DRAFT,
	SUBMITTED,
	VALIDATED,
	PUBLISHED
}
