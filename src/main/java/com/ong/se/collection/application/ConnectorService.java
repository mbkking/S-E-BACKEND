// Gestion et synchronisation des connecteurs KoboToolbox / ODK Central (M4, B43).
package com.ong.se.collection.application;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.ong.se.audit.AuditService;
import com.ong.se.collection.api.dto.ConnectorRequest;
import com.ong.se.collection.api.dto.ConnectorSyncView;
import com.ong.se.collection.api.dto.ConnectorView;
import com.ong.se.collection.api.dto.CreateSubmissionRequest;
import com.ong.se.collection.api.dto.SubmissionView;
import com.ong.se.collection.application.ConnectorRecordConverter.Converted;
import com.ong.se.collection.application.ConnectorRecordConverter.Question;
import com.ong.se.collection.application.ConnectorSource.SourceField;
import com.ong.se.collection.application.ConnectorSource.SourceRecord;
import com.ong.se.collection.domain.ConnectorEntity;
import com.ong.se.collection.domain.FormEntity;
import com.ong.se.collection.domain.FormVersionEntity;
import com.ong.se.collection.domain.SubmissionEntity;
import com.ong.se.collection.infrastructure.ConnectorRepository;
import com.ong.se.collection.infrastructure.FormRepository;
import com.ong.se.collection.infrastructure.SubmissionRepository;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.security.SecretCipher;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Un connecteur recupere les nouvelles soumissions d'un formulaire KoboToolbox ou ODK Central
 * et les cree comme collectes soumises du formulaire BINOV associe, au nom de l'auteur du
 * connecteur. Elles suivent ensuite le circuit habituel (validation superviseur puis finale,
 * jamais par l'importateur).
 *
 * <ul>
 * <li>Dedoublonnage : l'identifiant source (UUID Kobo/ODK, sinon UUID derive) devient le
 * {@code clientUuid} ; une soumission deja importee n'est jamais recreee.</li>
 * <li>Reprise : le curseur est la date de soumission de la derniere soumission traitee ;
 * au plus {@value #MAX_PER_RUN} soumissions par synchronisation.</li>
 * <li>Traitement partiel : chaque soumission a sa propre transaction ; une soumission
 * refusee (reponse invalide) est signalee sans bloquer les autres.</li>
 * </ul>
 */
@Service
public class ConnectorService {

	private static final String NOT_FOUND = "Ressource introuvable.";
	private static final int MAX_PER_RUN = 2000;
	private static final int MAX_REPORTED_ERRORS = 20;

	private final ConnectorRepository connectorRepository;
	private final FormRepository formRepository;
	private final SubmissionRepository submissionRepository;
	private final ProjectRefRepository projectRepository;
	private final UserRepository userRepository;
	private final SubmissionService submissionService;
	private final ConnectorRecordConverter converter;
	private final ConnectorHttp http;
	private final List<ConnectorSource> sources;
	private final SecretCipher cipher;
	private final ScopeGuard scopeGuard;
	private final PermissionEvaluator permissionEvaluator;
	private final AuditService auditService;
	private final ObjectMapper objectMapper;
	private final TransactionTemplate recordTransaction;

	public ConnectorService(ConnectorRepository connectorRepository, FormRepository formRepository,
			SubmissionRepository submissionRepository, ProjectRefRepository projectRepository,
			UserRepository userRepository, SubmissionService submissionService, ConnectorRecordConverter converter,
			ConnectorHttp http, List<ConnectorSource> sources, SecretCipher cipher, ScopeGuard scopeGuard,
			PermissionEvaluator permissionEvaluator, AuditService auditService, ObjectMapper objectMapper,
			PlatformTransactionManager transactionManager) {
		this.connectorRepository = connectorRepository;
		this.formRepository = formRepository;
		this.submissionRepository = submissionRepository;
		this.projectRepository = projectRepository;
		this.userRepository = userRepository;
		this.submissionService = submissionService;
		this.converter = converter;
		this.http = http;
		this.sources = sources;
		this.cipher = cipher;
		this.scopeGuard = scopeGuard;
		this.permissionEvaluator = permissionEvaluator;
		this.auditService = auditService;
		this.objectMapper = objectMapper;
		this.recordTransaction = new TransactionTemplate(transactionManager);
		this.recordTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	// -------------------------------------------------------------------------
	// Lecture
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<ConnectorView> list(AuthenticatedUser actor, UUID projectId) {
		scopeGuard.requireProject(actor.userId(), projectId);
		return connectorRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream().map(this::toView).toList();
	}

	@Transactional(readOnly = true)
	public ConnectorView get(AuthenticatedUser actor, UUID connectorId) {
		return toView(requireConnector(actor, connectorId));
	}

	/** Champs du formulaire source : teste aussi l'adresse et les identifiants. */
	@Transactional(readOnly = true)
	public List<SourceField> sourceFields(AuthenticatedUser actor, UUID connectorId) {
		ConnectorEntity connector = requireConnector(actor, connectorId);
		return source(connector).fields(connector, cipher.decrypt(connector.getSecretEncrypted()));
	}

	// -------------------------------------------------------------------------
	// Ecriture
	// -------------------------------------------------------------------------

	@Transactional
	public ConnectorView create(AuthenticatedUser actor, UUID projectId, ConnectorRequest request, String ip, String ua) {
		scopeGuard.requireProject(actor.userId(), projectId);
		ProjectRef project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (request.formId() == null) throw new ValidationException("formId", "requis");
		if (blank(request.secret())) throw new ValidationException("secret", "requis");

		ConnectorEntity connector = new ConnectorEntity(project.getOrganization().getId(), projectId,
				requireFormInProject(request.formId(), projectId), parseProvider(request.provider()),
				userRepository.findById(actor.userId()).orElse(null));
		apply(connector, request, true);
		connectorRepository.save(connector);
		audit(actor, "COLLECTION_CONNECTOR_CREATED", connector, ip, ua);
		return toView(connector);
	}

	@Transactional
	public ConnectorView update(AuthenticatedUser actor, UUID connectorId, ConnectorRequest request, String ip, String ua) {
		ConnectorEntity connector = requireConnector(actor, connectorId);
		if (request.formId() != null) connector.setForm(requireFormInProject(request.formId(), connector.getProjectId()));
		if (request.provider() != null && parseProvider(request.provider()) != connector.getProvider()) {
			throw new ValidationException("provider", "non modifiable : creez un autre connecteur");
		}
		apply(connector, request, false);
		if (Boolean.TRUE.equals(request.resetCursor())) connector.resetCursor();
		connectorRepository.save(connector);
		audit(actor, "COLLECTION_CONNECTOR_UPDATED", connector, ip, ua);
		return toView(connector);
	}

	@Transactional
	public void delete(AuthenticatedUser actor, UUID connectorId, String ip, String ua) {
		ConnectorEntity connector = requireConnector(actor, connectorId);
		audit(actor, "COLLECTION_CONNECTOR_DELETED", connector, ip, ua);
		connectorRepository.delete(connector);
	}

	private void apply(ConnectorEntity connector, ConnectorRequest request, boolean creating) {
		if (creating || request.name() != null) connector.setName(required(request.name(), "name"));
		if (creating || request.serverUrl() != null) connector.setServerUrl(http.requireAllowedBase(request.serverUrl()));
		if (creating || request.sourceRef() != null) connector.setSourceRef(required(request.sourceRef(), "sourceRef"));
		if (request.username() != null) connector.setUsername(blank(request.username()) ? null : request.username().trim());
		if (!blank(request.secret())) connector.setSecretEncrypted(cipher.encrypt(request.secret().trim()));
		if (request.fieldMapping() != null) connector.setFieldMapping(writeMapping(request.fieldMapping()));
		if (request.active() != null) connector.setActive(request.active());
		if (request.autoSync() != null) connector.setAutoSync(request.autoSync());

		if (connector.getProvider() == ConnectorEntity.Provider.ODK_CENTRAL && blank(connector.getUsername())) {
			throw new ValidationException("username", "requis pour ODK Central (e-mail du compte de service)");
		}
	}

	// -------------------------------------------------------------------------
	// Synchronisation
	// -------------------------------------------------------------------------

	/** Synchronisation demandee par un utilisateur, en son nom. */
	@Transactional
	public ConnectorSyncView sync(AuthenticatedUser actor, UUID connectorId, String ip, String ua) {
		ConnectorEntity connector = requireConnector(actor, connectorId);
		if (!connector.isActive()) throw new ValidationException("active", "connecteur desactive");
		return run(connector, actor, ip, ua);
	}

	/**
	 * Synchronisation periodique, au nom de l'auteur du connecteur, s'il a encore le droit
	 * d'importer sur ce projet ; sinon le connecteur est marque en echec sans rien importer.
	 */
	@Transactional
	public void syncScheduled(UUID connectorId) {
		ConnectorEntity connector = connectorRepository.findById(connectorId).orElse(null);
		if (connector == null || !connector.isActive() || !connector.isAutoSync()) return;

		UUID ownerId = connector.getCreatedBy() == null ? null : connector.getCreatedBy().getId();
		boolean allowed = ownerId != null && permissionEvaluator.hasPermission(ownerId, "import:collections");
		if (allowed) {
			try {
				scopeGuard.requireProject(ownerId, connector.getProjectId());
			} catch (RuntimeException e) {
				allowed = false;
			}
		}
		if (!allowed) {
			connector.recordSync("FAILED", "L'auteur du connecteur n'a plus le droit d'importer sur ce projet.", 0, 0, 0, null);
			connectorRepository.save(connector);
			return;
		}
		run(connector, new AuthenticatedUser(ownerId, null, 0), null, "connector-scheduler");
	}

	private ConnectorSyncView run(ConnectorEntity connector, AuthenticatedUser actor, String ip, String ua) {
		FormEntity form = connector.getForm();
		FormVersionEntity version = form.getPublishedVersion();
		if (version == null) {
			return fail(connector, actor, "Le formulaire BINOV n'est pas publie.", ip, ua);
		}

		List<SourceRecord> records;
		try {
			String secret = cipher.decrypt(connector.getSecretEncrypted());
			records = source(connector).fetchSince(connector, secret, connector.getLastCursor(), MAX_PER_RUN);
		} catch (ApiException e) {
			return fail(connector, actor, e.getMessage(), ip, ua);
		}

		List<Question> questions = converter.questions(version.getSchemaJson());
		Map<String, String> mapping = readMapping(connector.getFieldMapping());
		int imported = 0;
		int duplicates = 0;
		int errorCount = 0;
		List<String> errors = new ArrayList<>();
		String cursor = connector.getLastCursor();

		for (SourceRecord record : records) {
			if (!blank(record.submittedAt())) cursor = record.submittedAt();
			try {
				UUID clientUuid = clientUuid(connector, record);
				var existing = submissionRepository.findByClientUuid(clientUuid);
				if (existing.isPresent()) {
					if (!existing.get().getProject().getId().equals(connector.getProjectId())) {
						throw new ValidationException("clientUuid", "deja utilise par un autre projet");
					}
					duplicates++;
					continue;
				}

				Converted converted = converter.convert(record, questions, mapping);
				CreateSubmissionRequest request = new CreateSubmissionRequest(form.getId(), clientUuid, null,
						version.getId(), converted.payloadJson(), converted.latitude(), converted.longitude(), null,
						null, null, converted.collectionDate(), null, converted.respondentRef(), null);
				recordTransaction.executeWithoutResult(status -> {
					SubmissionView created = submissionService.create(actor, request, ip, ua);
					submissionService.submit(actor, created.id(), ip, ua);
				});
				imported++;
			} catch (ApiException e) {
				errorCount++;
				if (errors.size() < MAX_REPORTED_ERRORS) errors.add(label(record) + " : " + e.getMessage());
			} catch (RuntimeException e) {
				errorCount++;
				if (errors.size() < MAX_REPORTED_ERRORS) errors.add(label(record) + " : erreur de traitement");
			}
		}

		String status = errorCount == 0 ? "SUCCESS" : "PARTIAL";
		String message = records.isEmpty() ? "Aucune nouvelle soumission."
				: imported + " importee(s), " + duplicates + " deja presente(s), " + errorCount + " en erreur.";
		connector.recordSync(status, message, imported, duplicates, errorCount, cursor);
		connectorRepository.save(connector);
		audit(actor, "COLLECTION_CONNECTOR_SYNCED", connector, ip, ua);
		return new ConnectorSyncView(status, records.size(), imported, duplicates, errorCount, errors, cursor,
				records.size() >= MAX_PER_RUN);
	}

	private ConnectorSyncView fail(ConnectorEntity connector, AuthenticatedUser actor, String message, String ip, String ua) {
		connector.recordSync("FAILED", message, 0, 0, 0, null);
		connectorRepository.save(connector);
		audit(actor, "COLLECTION_CONNECTOR_SYNC_FAILED", connector, ip, ua);
		return new ConnectorSyncView("FAILED", 0, 0, 0, 0, List.of(message), connector.getLastCursor(), false);
	}

	/** UUID de la soumission source (ODK : "uuid:..."), sinon UUID stable derive de son identifiant. */
	private static UUID clientUuid(ConnectorEntity connector, SourceRecord record) {
		String raw = record.id() == null ? "" : record.id().trim().replaceFirst("(?i)^uuid:", "");
		try {
			return UUID.fromString(raw);
		} catch (IllegalArgumentException e) {
			if (raw.isBlank()) throw new ValidationException("id", "soumission source sans identifiant");
			String seed = connector.getProvider() + ":" + connector.getServerUrl() + ":" + connector.getSourceRef() + ":" + raw;
			return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
		}
	}

	// -------------------------------------------------------------------------
	// Outils
	// -------------------------------------------------------------------------

	private ConnectorEntity requireConnector(AuthenticatedUser actor, UUID connectorId) {
		ConnectorEntity connector = connectorRepository.findById(connectorId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		try {
			scopeGuard.requireProject(actor.userId(), connector.getProjectId());
		} catch (RuntimeException e) {
			throw new NotFoundException(NOT_FOUND);
		}
		return connector;
	}

	private FormEntity requireFormInProject(UUID formId, UUID projectId) {
		FormEntity form = formRepository.findById(formId).orElseThrow(() -> new ValidationException("formId", "formulaire introuvable"));
		if (!form.getProject().getId().equals(projectId)) throw new ValidationException("formId", "formulaire hors projet");
		return form;
	}

	private ConnectorSource source(ConnectorEntity connector) {
		return sources.stream()
				.filter(source -> source.provider() == connector.getProvider())
				.findFirst()
				.orElseThrow(() -> new ValidationException("provider", "source non prise en charge"));
	}

	private static ConnectorEntity.Provider parseProvider(String value) {
		if (value == null) throw new ValidationException("provider", "requis (KOBO ou ODK_CENTRAL)");
		String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
		return switch (normalized) {
			case "KOBO", "KOBOTOOLBOX" -> ConnectorEntity.Provider.KOBO;
			case "ODK", "ODK_CENTRAL", "CENTRAL" -> ConnectorEntity.Provider.ODK_CENTRAL;
			default -> throw new ValidationException("provider", "valeur attendue KOBO ou ODK_CENTRAL");
		};
	}

	private String writeMapping(Map<String, String> mapping) {
		Map<String, String> clean = new LinkedHashMap<>();
		mapping.forEach((question, path) -> {
			if (!blank(question) && !blank(path)) clean.put(question.trim(), path.trim());
		});
		return objectMapper.writeValueAsString(clean);
	}

	private Map<String, String> readMapping(String json) {
		try {
			Map<String, String> mapping = objectMapper.readValue(json == null ? "{}" : json, new TypeReference<Map<String, String>>() { });
			return mapping == null ? Map.of() : mapping;
		} catch (RuntimeException e) {
			return Map.of();
		}
	}

	private ConnectorView toView(ConnectorEntity c) {
		return new ConnectorView(c.getId(), c.getProjectId(), c.getForm().getId(), c.getName(), c.getProvider().name(),
				c.getServerUrl(), c.getSourceRef(), c.getUsername(), !blank(c.getSecretEncrypted()),
				readMapping(c.getFieldMapping()), c.isActive(), c.isAutoSync(), c.getLastSyncAt(), c.getLastCursor(),
				c.getLastStatus(), c.getLastMessage(), c.getLastImported(), c.getLastDuplicates(), c.getLastErrors(),
				c.getCreatedAt(), c.getUpdatedAt(), c.getVersion());
	}

	private void audit(AuthenticatedUser actor, String action, ConnectorEntity connector, String ip, String ua) {
		auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null,
				"CollectionConnector", connector.getId() == null ? null : connector.getId().toString(), ip, ua);
	}

	private static String label(SourceRecord record) {
		return "Soumission " + (blank(record.id()) ? "sans identifiant" : record.id());
	}

	private static String required(String value, String field) {
		if (blank(value)) throw new ValidationException(field, "requis");
		return value.trim();
	}

	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}
}
