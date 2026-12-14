// Controle des pieces justificatives citees par les autres modules (B38).
package com.ong.se.document.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.ong.se.common.error.ValidationException;
import com.ong.se.document.domain.Document;
import com.ong.se.document.domain.DocumentStatus;
import com.ong.se.document.infrastructure.DocumentRepository;
import com.ong.se.project.domain.ProjectRef;

/**
 * Une preuve citee par identifiant (avancement, action corrective, mission, intervention,
 * recommandation, jalon, mesure d'attenuation) doit :
 * <ul>
 * <li>exister ;</li>
 * <li>etre finalisee ({@code ACTIVE}) : un brouillon dont l'envoi a echoue ne prouve rien ;</li>
 * <li>appartenir au meme projet, ou etre un document de l'organisation sans projet.</li>
 * </ul>
 * Un document d'un autre projet ou d'une autre organisation est refuse sans en reveler
 * l'existence.
 */
@Component
public class EvidenceGuard {

	private static final String FIELD = "evidenceDocumentIds";

	private final DocumentRepository documentRepository;

	public EvidenceGuard(DocumentRepository documentRepository) {
		this.documentRepository = documentRepository;
	}

	/** Sans effet si la liste est absente ou vide. */
	public void requireUsable(Collection<UUID> documentIds, ProjectRef project) {
		if (documentIds == null || documentIds.isEmpty()) {
			return;
		}

		List<UUID> distinct = documentIds.stream().distinct().toList();
		Map<UUID, Document> found = documentRepository.findAllById(distinct).stream()
				.collect(Collectors.toMap(Document::getId, Function.identity()));

		for (UUID id : distinct) {
			Document document = found.get(id);
			if (document == null || !belongsTo(document, project)) {
				throw new ValidationException(FIELD, "pièce introuvable : " + id);
			}
			if (document.getStatus() != DocumentStatus.ACTIVE) {
				throw new ValidationException(FIELD, "pièce non finalisée : " + id);
			}
		}
	}

	/** Variante pour une preuve unique (mesure d'attenuation). */
	public void requireUsable(UUID documentId, ProjectRef project) {
		if (documentId != null) {
			requireUsable(List.of(documentId), project);
		}
	}

	private static boolean belongsTo(Document document, ProjectRef project) {
		if (project == null) {
			return false;
		}
		if (document.getProject() != null) {
			return document.getProject().getId().equals(project.getId());
		}
		return document.getOrganization() != null && project.getOrganization() != null
				&& document.getOrganization().getId().equals(project.getOrganization().getId());
	}
}
