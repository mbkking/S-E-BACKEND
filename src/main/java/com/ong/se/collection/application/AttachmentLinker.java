// Rattachement des pieces jointes citees dans les reponses d'une collecte (B42).
package com.ong.se.collection.application;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.ong.se.collection.domain.AttachmentEntity;
import com.ong.se.collection.domain.SubmissionEntity;
import com.ong.se.collection.infrastructure.AttachmentRepository;
import com.ong.se.common.security.AuthenticatedUser;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Une piece jointe deposee avant la collecte (sans {@code submissionId}) n'etait lisible que
 * par son auteur et aucune route ne la rattachait ensuite. Chaque fois qu'une version de la
 * collecte est enregistree, les pieces citees dans les reponses ({@code attachmentId}, ou
 * {@code id} d'une reponse fichier/photo) sont rattachees a la collecte.
 *
 * Garde-fous : seules les pieces deposees par l'auteur de l'enregistrement et encore libres
 * sont rattachees ; une piece d'un autre, ou deja rattachee ailleurs, est ignoree.
 */
@Component
public class AttachmentLinker {

	private final AttachmentRepository attachmentRepository;
	private final ObjectMapper objectMapper;

	public AttachmentLinker(AttachmentRepository attachmentRepository, ObjectMapper objectMapper) {
		this.attachmentRepository = attachmentRepository;
		this.objectMapper = objectMapper;
	}

	public void link(AuthenticatedUser actor, SubmissionEntity submission, String payloadJson) {
		Set<UUID> cited = citedIds(payloadJson);
		if (cited.isEmpty()) {
			return;
		}

		for (AttachmentEntity attachment : attachmentRepository.findAllById(cited)) {
			boolean free = attachment.getSubmission() == null;
			boolean own = attachment.getCreatedBy() != null
					&& attachment.getCreatedBy().getId().equals(actor.userId());
			if (free && own) {
				attachment.setSubmission(submission);
				attachmentRepository.save(attachment);
			}
		}
	}

	private Set<UUID> citedIds(String payloadJson) {
		Set<UUID> ids = new HashSet<>();
		if (payloadJson == null || payloadJson.isBlank()) {
			return ids;
		}

		try {
			collect(objectMapper.readTree(payloadJson), ids);
		} catch (RuntimeException invalidJson) {
			// Le validateur de formulaire a deja refuse un JSON invalide : rien a rattacher.
		}
		return ids;
	}

	private static void collect(JsonNode node, Set<UUID> ids) {
		if (node == null) {
			return;
		}
		if (node.isObject()) {
			for (Map.Entry<String, JsonNode> field : node.properties()) {
				String key = field.getKey();
				JsonNode value = field.getValue();
				if (("attachmentId".equals(key) || "id".equals(key)) && value.isString()) {
					parse(value.asString(), ids);
				} else {
					collect(value, ids);
				}
			}
		} else if (node.isArray()) {
			for (JsonNode item : node) {
				collect(item, ids);
			}
		}
	}

	private static void parse(String value, Set<UUID> ids) {
		try {
			ids.add(UUID.fromString(value.trim()));
		} catch (IllegalArgumentException notAnId) {
			// Valeur libre : pas une reference de piece jointe.
		}
	}
}
