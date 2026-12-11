package com.ong.se.identity.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ForbiddenException;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.api.dto.AcceptInvitationRequest;
import com.ong.se.identity.api.dto.OrganizationInvitationRequest;
import com.ong.se.identity.api.dto.OrganizationInvitationView;
import com.ong.se.identity.domain.OrganizationInvitation;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.OrganizationInvitationRepository;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;

@Service
public class OrganizationInvitationService {

	private final OrganizationInvitationRepository invitationRepository;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final UserRoleAssignmentRepository assignmentRepository;

	public OrganizationInvitationService(OrganizationInvitationRepository invitationRepository,
			UserRepository userRepository, RoleRepository roleRepository,
			UserRoleAssignmentRepository assignmentRepository) {
		this.invitationRepository = invitationRepository;
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.assignmentRepository = assignmentRepository;
	}

	@Transactional
	public OrganizationInvitationView create(AuthenticatedUser actor, OrganizationInvitationRequest request) {
		User admin = currentUser(actor);
		if (admin.getOrganization() == null) throw new ForbiddenException("Organisation introuvable");
		String email = normalizeEmail(request.email());
		Role role = null;
		if (request.roleId() != null) {
			role = roleRepository.findById(request.roleId()).orElseThrow(() -> new NotFoundException("Role introuvable"));
			if (role.getOrganization() == null || !role.getOrganization().getId().equals(admin.getOrganization().getId())) {
				throw new NotFoundException("Role introuvable");
			}
		}
		int hours = request.expiresInHours() == null ? 72 : request.expiresInHours();
		if (hours < 1 || hours > 720) throw new ValidationException("expiresInHours", "doit ?tre entre 1 et 720");
		String rawToken = UUID.randomUUID() + "-" + UUID.randomUUID();
		OrganizationInvitation inv = new OrganizationInvitation(admin.getOrganization(), email, role, hash(rawToken),
				Instant.now().plus(hours, ChronoUnit.HOURS), admin);
		inv.setNote(request.note());
		invitationRepository.save(inv);
		return toView(inv, rawToken);
	}

	@Transactional(readOnly = true)
	public List<OrganizationInvitationView> list(AuthenticatedUser actor) {
		User admin = currentUser(actor);
		if (admin.getOrganization() == null) return List.of();
		return invitationRepository.findByOrganizationIdOrderByCreatedAtDesc(admin.getOrganization().getId()).stream()
				.map(i -> toView(i, null)).toList();
	}

	@Transactional
	public OrganizationInvitationView revoke(AuthenticatedUser actor, UUID invitationId) {
		User admin = currentUser(actor);
		OrganizationInvitation inv = invitationRepository.findByIdAndOrganizationId(invitationId, admin.getOrganization().getId())
				.orElseThrow(() -> new NotFoundException("Invitation introuvable"));
		if ("ACCEPTED".equals(inv.getStatus())) throw new ConflictException("Invitation deja acceptee");
		inv.setStatus("REVOKED");
		inv.setRevokedAt(Instant.now());
		invitationRepository.save(inv);
		return toView(inv, null);
	}

	@Transactional
	public OrganizationInvitationView accept(AuthenticatedUser actor, AcceptInvitationRequest request) {
		User user = currentUser(actor);
		OrganizationInvitation inv = invitationRepository.findByTokenHash(hash(request.token().trim()))
				.orElseThrow(() -> new NotFoundException("Invitation introuvable"));
		if (!"PENDING".equals(inv.getStatus())) throw new ConflictException("Invitation non active");
		if (inv.getExpiresAt().isBefore(Instant.now())) {
			inv.setStatus("EXPIRED");
			invitationRepository.save(inv);
			throw new ConflictException("Invitation expiree");
		}
		if (!normalizeEmail(user.getEmail()).equals(normalizeEmail(inv.getEmail()))) {
			throw new ForbiddenException("Cette invitation ne correspond pas a votre compte");
		}
		if (user.getOrganization() == null || !user.getOrganization().getId().equals(inv.getOrganization().getId())) {
			// Only allow if user belongs to same org (client org scope) - do not move users across orgs
			throw new ForbiddenException("Invitation hors organisation");
		}
		if (inv.getRole() != null) {
			boolean already = assignmentRepository.findByUserId(user.getId()).stream()
					.anyMatch(a -> a.getRole() != null && a.getRole().getId().equals(inv.getRole().getId())
							&& a.getOrganization() != null && a.getOrganization().getId().equals(inv.getOrganization().getId()));
			if (!already) {
				UserRoleAssignment assignment = new UserRoleAssignment(user, inv.getRole(), inv.getOrganization(),
						null, null, null, null, null, inv.getInvitedBy() == null ? null : inv.getInvitedBy().getId());
				assignmentRepository.save(assignment);
			}
		}
		inv.setStatus("ACCEPTED");
		inv.setAcceptedAt(Instant.now());
		inv.setAcceptedBy(user);
		invitationRepository.save(inv);
		return toView(inv, null);
	}

	private User currentUser(AuthenticatedUser actor) {
		return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException("Utilisateur introuvable"));
	}

	private String normalizeEmail(String email) {
		if (email == null || email.isBlank()) throw new ValidationException("email", "email requis");
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private String hash(String raw) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(md.digest(raw.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception e) {
			throw new IllegalStateException("Cannot hash token", e);
		}
	}

	private OrganizationInvitationView toView(OrganizationInvitation inv, String rawToken) {
		return new OrganizationInvitationView(inv.getId(),
				inv.getOrganization() == null ? null : inv.getOrganization().getId(),
				inv.getEmail(),
				inv.getRole() == null ? null : inv.getRole().getId(),
				inv.getRole() == null ? null : inv.getRole().getCode(),
				inv.getStatus(),
				inv.getExpiresAt(), inv.getCreatedAt(), inv.getAcceptedAt(), inv.getRevokedAt(), inv.getNote(), rawToken);
	}
}
