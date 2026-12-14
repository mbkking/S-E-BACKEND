// DTO de creation ou de modification d'un connecteur de collecte (M4, B43).
package com.ong.se.collection.api.dto;

import java.util.Map;
import java.util.UUID;

import jakarta.validation.constraints.Size;

/**
 * Creation : formId, name, provider, serverUrl, sourceRef et secret obligatoires.
 * Modification : seuls les champs presents changent ; {@code secret} absent conserve le secret.
 *
 * @param provider     KOBO ou ODK_CENTRAL
 * @param sourceRef    Kobo : identifiant de l'asset ; ODK Central : idProjet/idFormulaire
 * @param username     ODK Central : e-mail du compte de service (inutile pour Kobo)
 * @param secret       Kobo : jeton d'API ; ODK Central : mot de passe. Jamais renvoye.
 * @param fieldMapping questionId -> chemin source, plus meta:date, meta:respondent,
 *                     meta:latitude, meta:longitude ; les questions absentes sont associees
 *                     automatiquement par identifiant
 * @param resetCursor  true pour reprendre toutes les soumissions depuis le debut
 */
public record ConnectorRequest(
        UUID formId,
        @Size(max = 160) String name,
        String provider,
        @Size(max = 500) String serverUrl,
        @Size(max = 200) String sourceRef,
        @Size(max = 200) String username,
        @Size(max = 2000) String secret,
        Map<String, String> fieldMapping,
        Boolean active,
        Boolean autoSync,
        Boolean resetCursor) {
}
