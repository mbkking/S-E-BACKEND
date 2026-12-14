// DTO du resultat d'une synchronisation de connecteur (M4, B43).
package com.ong.se.collection.api.dto;

import java.util.List;

/**
 * @param status  SUCCESS, PARTIAL (des soumissions en erreur) ou FAILED (connexion impossible)
 * @param errors  premieres erreurs, une par soumission refusee
 * @param more    true s'il reste des soumissions a recuperer (plafond par synchronisation)
 */
public record ConnectorSyncView(
        String status,
        int fetched,
        int imported,
        int duplicates,
        int errorCount,
        List<String> errors,
        String cursor,
        boolean more) {
}
