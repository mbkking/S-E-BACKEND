// Zone geographique cible d'un projet. Un seul niveau est stocke ; les niveaux
// ancetres eventuellement transmis servent a verifier la coherence de la chaine.
package com.ong.se.project.api.dto;

import java.util.UUID;

public record ProjectZoneInput(UUID regionId, UUID departmentId, UUID communeId, UUID villageId) {
}
