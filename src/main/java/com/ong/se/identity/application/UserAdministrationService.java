package com.ong.se.identity.application;

import java.security.SecureRandom;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.identity.api.dto.AssignmentView;
import com.ong.se.identity.api.dto.CreateUserRequest;
import com.ong.se.identity.api.dto.CreatedUserResponse;
import com.ong.se.identity.api.dto.UpdateUserRequest;
import com.ong.se.identity.api.dto.UserDetail;
import com.ong.se.identity.api.dto.UserListItem;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;

/**
 * Administration des comptes (E6, U-01 à U-03) : liste filtrée au périmètre de
 * l'appelant, création avec mot de passe temporaire (B-04), fiche, modification
 * de profil restreinte (B-08) et commandes de cycle de vie (U-03).
 *
 * <p><strong>Refus par défaut</strong> : toute ressource utilisateur hors du
 * périmètre de l'acteur est un 404 identique à une ressource inexistante
 * (B-12). Les changements de droits (activation, désactivation) incrémentent
 * {@code authz_version} via {@link AuthorizationVersionService} (N-06) et la
 * désactivation révoque les sessions (U-03).</p>
 */
@Service
public class UserAdministrationService {

	public static final String ACTION_USER_CREATED = "USER_CREATED";

	public static final String ACTION_USER_UPDATED = "USER_UPDATED";

	public static final String ACTION_USER_ACTIVATED = "USER_ACTIVATED";

	public static final String ACTION_USER_DEACTIVATED = "USER_DEACTIVATED";

	public static final String ACTION_USER_UNLOCKED = "USER_UNLOCKED";

	static final String ENTITY_USER = "USER";

	static final String REASON_ACCOUNT_DEACTIVATED = "ACCOUNT_DEACTIVATED";

	/** Détail identique pour « hors périmètre » et « inexistant » (B-12). */
	private static final String NOT_FOUND_DETAIL = "Ressource introuvable.";

	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

	private static final int TEMPORARY_PASSWORD_LENGTH = 20;

	private static final char[] TEMPORARY_PASSWORD_ALPHABET =
			"ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789".toCharArray();

	private static final SecureRandom RANDOM = new SecureRandom();

	/** Champs de tri autorisés sur la liste des comptes (défaut : email croissant). */
	public static final SortWhitelist SORT_WHITELIST =
			SortWhitelist.of("email", "firstName", "lastName", "createdAt").withDefault("email",
					org.springframework.data.domain.Sort.Direction.ASC);

	private final UserRepository userRepository;

	private final OrganizationRepository organizationRepository;

	private final UserRoleAssignmentRepository assignmentRepository;

	private final AuditService auditService;

	private final ScopeGuard scopeGuard;

	private final SessionRevocationService sessionRevocationService;

	private final AuthorizationVersionService authorizationVersionService;

	private final LastRoleAdministratorGuard lastRoleAdministratorGuard;

	private final PasswordEncoder passwordEncoder;

	private final PasswordPolicy passwordPolicy;

	public UserAdministrationService(UserRepository userRepository, OrganizationRepository organizationRepository,
			UserRoleAssignmentRepository assignmentRepository, AuditService auditService, ScopeGuard scopeGuard,
			SessionRevocationService sessionRevocationService,
			AuthorizationVersionService authorizationVersionService, LastRoleAdministratorGuard lastRoleAdministratorGuard,
			PasswordEncoder passwordEncoder, PasswordPolicy passwordPolicy) {
		this.userRepository = userRepository;
		this.organizationRepository = organizationRepository;
		this.assignmentRepository = assignmentRepository;
		this.auditService = auditService;
		this.scopeGuard = scopeGuard;
		this.sessionRevocationService = sessionRevocationService;
		this.authorizationVersionService = authorizationVersionService;
		this.lastRoleAdministratorGuard = lastRoleAdministratorGuard;
		this.passwordEncoder = passwordEncoder;
		this.passwordPolicy = passwordPolicy;
	}

	/**
	 * Liste des comptes (U-01) : recherche libre, filtre d'état, filtre par rôle
	 * et pagination. Restreinte aux organisations couvertes par les
	 * affectations de l'appelant ; sans couverture, la page est vide.
	 */
	@Transactional(readOnly = true)
	public Page<UserListItem> list(AuthenticatedUser actor, String query, String status, UUID roleId,
			Pageable pageable) {
		Specification<User> specification = statusFilter(status);
		Set<UUID> organizationIds = organizationIdsOf(actor.userId());
		if (organizationIds.isEmpty()) {
			return Page.empty(pageable);
		}
		specification = specification.and(inOrganizations(organizationIds));
		if (query != null && !query.isBlank()) {
			specification = specification.and(search(query));
		}
		if (roleId != null) {
			specification = specification.and(inRole(roleId));
		}
		return userRepository.findAll(specification, pageable).map(this::toListItem);
	}

	/**
	 * Création de compte (U-01, B-04) : aucun mot de passe dans la requête, le
	 * serveur en génère un temporaire renvoyé une seule fois, avec
	 * {@code must_change_password=true}. Le compte créé est actif.
	 */
	@Transactional
	public CreatedUserResponse create(AuthenticatedUser actor, CreateUserRequest request, String ip,
			String userAgent) {
		User actorUser = requireActor(actor);
		UUID organizationId = request.organizationId() != null ? request.organizationId()
				: actorUser.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);
		Organization organization = organizationRepository.findById(organizationId)
				.orElseThrow(UserAdministrationService::notFound);

		String email = normalizeEmail(request.email());
		if (userRepository.existsByEmail(email)) {
			throw new ConflictException("Un compte existe déjà avec cette adresse e-mail.");
		}

		String temporaryPassword = generateTemporaryPassword();
		passwordPolicy.validate(temporaryPassword, "password");

		User user = new User(organization, email, request.firstName().trim(), request.lastName().trim(),
				passwordEncoder.encode(temporaryPassword));
		user.setPhone(trimToNull(request.phone()));
		user.setActive(true);
		user.setMustChangePassword(true);
		user.setCreatedBy(actor.userId());
		userRepository.save(user);

		String afterData = "{\"fields\":[\"email\",\"firstName\",\"lastName\",\"phone\"],\"organizationId\":\""
				+ organizationId + "\"}";
		audit(actor.userId(), ACTION_USER_CREATED, null, afterData, user.getId().toString(), ip, userAgent);
		return new CreatedUserResponse(user.getId(), user.getEmail(), temporaryPassword, true);
	}

	/** Fiche utilisateur (U-02) : profil, affectations et permissions effectives. */
	@Transactional(readOnly = true)
	public UserDetail detail(AuthenticatedUser actor, UUID userId) {
		return toDetail(requireTarget(actor, userId));
	}

	/**
	 * Modification de profil (U-02, B-08) : seuls les champs de profil sont
	 * recevables — le statut est refusé (400) au profit des commandes
	 * {@code activate}/{@code deactivate}. {@code If-Match} optionnel : version
	 * obsolète → 409.
	 */
	@Transactional
	public UserDetail update(AuthenticatedUser actor, UUID userId, UpdateUserRequest request, String ifMatch,
			String ip, String userAgent) {
		User user = requireTarget(actor, userId);
		requireMatchingVersion(user.getVersion(), ifMatch);

		Set<String> provided = request.getProvided();
		if (provided.isEmpty()) {
			throw new ValidationException("body", "au moins un champ à modifier est requis");
		}
		if (provided.contains("active")) {
			throw new ValidationException("active",
					"le statut se modifie avec POST /users/{userId}/activate ou /deactivate");
		}

		if (provided.contains("email")) {
			String email = request.getEmail() == null ? "" : request.getEmail().trim();
			if (email.isEmpty() || !EMAIL_PATTERN.matcher(email).matches()) {
				throw new ValidationException("email", "adresse e-mail invalide");
			}
			String normalized = normalizeEmail(email);
			User existing = userRepository.findByEmail(normalized).orElse(null);
			if (existing != null && !existing.getId().equals(user.getId())) {
				throw new ConflictException("Un compte existe déjà avec cette adresse e-mail.");
			}
			user.setEmail(normalized);
		}
		if (provided.contains("firstName")) {
			user.setFirstName(requireNonBlank(request.getFirstName(), "firstName"));
		}
		if (provided.contains("lastName")) {
			user.setLastName(requireNonBlank(request.getLastName(), "lastName"));
		}
		if (provided.contains("phone")) {
			user.setPhone(requireNonBlank(request.getPhone(), "phone"));
		}
		userRepository.save(user);

		String afterData = fieldsJson(provided);
		audit(actor.userId(), ACTION_USER_UPDATED, null, afterData, user.getId().toString(), ip, userAgent);
		return toDetail(user);
	}

	/**
	 * Activation (U-03) : idempotent — un compte déjà actif renvoie aussi 200 et
	 * reste journalisé. Un changement effectif incrémente {@code authz_version}.
	 */
	@Transactional
	public UserDetail activate(AuthenticatedUser actor, UUID userId, String ip, String userAgent) {
		User user = requireTarget(actor, userId);
		boolean wasActive = user.isActive();
		if (!wasActive) {
			user.setActive(true);
			userRepository.save(user);
			authorizationVersionService.bump(user.getId());
		}
		audit(actor.userId(), ACTION_USER_ACTIVATED, json("active", wasActive), json("active", true),
				user.getId().toString(), ip, userAgent);
		return toDetail(user);
	}

	/**
	 * Désactivation (U-03) : refuse le retrait du dernier droit d'administration
	 * des rôles (B-10), révoque toutes les sessions et tous les refresh tokens
	 * de la cible (U-03) puis invalide ses droits (N-06). Idempotent.
	 */
	@Transactional
	public UserDetail deactivate(AuthenticatedUser actor, UUID userId, String ip, String userAgent) {
		User user = requireTarget(actor, userId);
		lastRoleAdministratorGuard.ensureDeactivationKeepsRoleAdministrator(user, ACTION_USER_DEACTIVATED, ip,
				userAgent);
		boolean wasActive = user.isActive();
		if (wasActive) {
			user.setActive(false);
			userRepository.save(user);
			sessionRevocationService.revokeSessions(user.getId(), null, REASON_ACCOUNT_DEACTIVATED);
			authorizationVersionService.bump(user.getId());
		}
		audit(actor.userId(), ACTION_USER_DEACTIVATED, json("active", wasActive), json("active", false),
				user.getId().toString(), ip, userAgent);
		return toDetail(user);
	}

	/**
	 * Déverrouillage (Cat. A2.7) : efface le verrou temporaire et le compteur
	 * d'échecs. Idempotent — un compte non verrouillé renvoie aussi 200.
	 */
	@Transactional
	public UserDetail unlock(AuthenticatedUser actor, UUID userId, String ip, String userAgent) {
		User user = requireTarget(actor, userId);
		boolean wasLocked = user.getLockedUntil() != null || user.getFailedLoginAttempts() > 0;
		if (wasLocked) {
			user.setLockedUntil(null);
			user.setFailedLoginAttempts(0);
			userRepository.save(user);
		}
		audit(actor.userId(), ACTION_USER_UNLOCKED, json("locked", wasLocked), json("locked", false),
				user.getId().toString(), ip, userAgent);
		return toDetail(user);
	}

	// ---------------------------------------------------------------------
	// Périmètre et chargement
	// ---------------------------------------------------------------------

	private User requireActor(AuthenticatedUser actor) {
		if (actor == null || actor.userId() == null) {
			throw new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise.");
		}
		return userRepository.findById(actor.userId()).orElseThrow(
				() -> new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise."));
	}

	/** Charge la cible et applique le contrôle d'organisation (404 hors périmètre, B-12). */
	private User requireTarget(AuthenticatedUser actor, UUID userId) {
		User user = userId == null ? null : userRepository.findById(userId).orElse(null);
		if (user == null) {
			throw notFound();
		}
		scopeGuard.requireOrganization(actor.userId(), user.getOrganization().getId());
		return user;
	}

	private Set<UUID> organizationIdsOf(UUID userId) {
		Set<UUID> organizationIds = new LinkedHashSet<>();
		for (UserRoleAssignment assignment : assignmentRepository.findByUserId(userId)) {
			organizationIds.add(assignment.getOrganization().getId());
		}
		return organizationIds;
	}

	private static NotFoundException notFound() {
		return new NotFoundException(NOT_FOUND_DETAIL);
	}

	// ---------------------------------------------------------------------
	// Spécifications de liste
	// ---------------------------------------------------------------------

	private static Specification<User> statusFilter(String status) {
		if (status == null || status.isBlank()) {
			return (root, query, cb) -> cb.conjunction();
		}
		String value = status.trim().toLowerCase(Locale.ROOT);
		if ("active".equals(value)) {
			return (root, query, cb) -> cb.isTrue(root.get("active"));
		}
		if ("inactive".equals(value)) {
			return (root, query, cb) -> cb.isFalse(root.get("active"));
		}
		throw new ValidationException("status", "valeurs attendues : active ou inactive");
	}

	private static Specification<User> inOrganizations(Set<UUID> organizationIds) {
		return (root, query, cb) -> root.get("organization").get("id").in(organizationIds);
	}

	private static Specification<User> search(String query) {
		String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
		return (root, query_, cb) -> cb.or(
				cb.like(cb.lower(root.get("email")), pattern),
				cb.like(cb.lower(root.get("firstName")), pattern),
				cb.like(cb.lower(root.get("lastName")), pattern));
	}

	private static Specification<User> inRole(UUID roleId) {
		return (root, query, cb) -> {
			var subquery = query.subquery(UUID.class);
			var assignment = subquery.from(UserRoleAssignment.class);
			subquery.select(assignment.get("user").get("id"));
			subquery.where(cb.equal(assignment.get("role").get("id"), roleId));
			return root.get("id").in(subquery);
		};
	}

	// ---------------------------------------------------------------------
	// Projection, audit et utilitaires
	// ---------------------------------------------------------------------

	private UserListItem toListItem(User user) {
		return new UserListItem(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
				user.isActive(), user.isMustChangePassword(), user.getLastLoginAt());
	}

	private UserDetail toDetail(User user) {
		List<AssignmentView> roles = assignmentRepository.findByUserId(user.getId()).stream()
				.sorted(Comparator.comparing(UserRoleAssignment::getAssignedAt)
						.thenComparing(assignment -> assignment.getId().toString()))
				.map(AssignmentViews::of)
				.toList();
		List<String> permissions = assignmentRepository.findPermissionCodesByUserId(user.getId());
		return new UserDetail(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(), user.getPhone(),
				user.isActive(), user.isMustChangePassword(), user.getLockedUntil(), user.getFailedLoginAttempts(),
				user.getLastLoginAt(), user.getPasswordChangedAt(), user.getCreatedAt(), user.getVersion(), roles,
				permissions);
	}

	private void audit(UUID actorId, String action, String beforeData, String afterData, String entityId, String ip,
			String userAgent) {
		auditService.record(AuditService.ACTOR_USER, actorId, action, AuditService.OUTCOME_SUCCESS, null, ENTITY_USER,
				entityId, beforeData, afterData, ip, userAgent);
	}

	/** Vérification {@code If-Match} optionnelle : version obsolète → 409 (U-02). */
	private static void requireMatchingVersion(long currentVersion, String ifMatch) {
		if (ifMatch == null || ifMatch.isBlank()) {
			return;
		}
		String presented = ifMatch.trim();
		if (presented.length() >= 2 && presented.startsWith("\"") && presented.endsWith("\"")) {
			presented = presented.substring(1, presented.length() - 1);
		}
		long version;
		try {
			version = Long.parseLong(presented);
		}
		catch (NumberFormatException ex) {
			throw new ValidationException("If-Match", "version invalide : un nombre entier est attendu");
		}
		if (version != currentVersion) {
			throw new ConflictException("Version obsolète : la ressource a été modifiée entre-temps.");
		}
	}

	private static String generateTemporaryPassword() {
		char[] characters = new char[TEMPORARY_PASSWORD_LENGTH];
		for (int index = 0; index < characters.length; index++) {
			characters[index] = TEMPORARY_PASSWORD_ALPHABET[RANDOM.nextInt(TEMPORARY_PASSWORD_ALPHABET.length)];
		}
		return new String(characters);
	}

	private static String normalizeEmail(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}

	private static String requireNonBlank(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new ValidationException(field, "ne peut pas être vide");
		}
		return value.trim();
	}

	private static String trimToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	private static String fieldsJson(Set<String> fields) {
		return "{\"fields\":[" + fields.stream().sorted().map(field -> "\"" + field + "\"")
				.collect(java.util.stream.Collectors.joining(",")) + "]}";
	}

	private static String json(String field, boolean value) {
		return "{\"" + field + "\":" + value + "}";
	}
}
