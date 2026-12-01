package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.identity.application.RoleAdministrationService;
import com.ong.se.identity.domain.Permission;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.PermissionRepository;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

/**
 * E6 — administration des rôles (U-06, U-07, B-07, B-13, N-06) : création de
 * rôles personnalisés à code unique, libellés modifiables, rôles système
 * protégés et remplacement atomique des permissions avec réévaluation des
 * porteurs.
 */
@AutoConfigureMockMvc
@Transactional
class RoleAdministrationIntegrationTest extends PostgresIntegrationTest {

	private static final String ROLES_URL = "/api/v1/roles";

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final MediaType JSON = MediaType.APPLICATION_JSON;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private OrganizationRepository organizationRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRoleAssignmentRepository assignmentRepository;

	@Autowired
	private AuditEventRepository auditEventRepository;

	@Autowired
	private PermissionRepository permissionRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	// ---------------------------------------------------------------------
	// Liste, création, détail (U-06)
	// ---------------------------------------------------------------------

	@Test
	void listExposesSystemAndCustomRoles() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		String body = mockMvc.perform(get(ROLES_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").isArray())
				.andReturn().getResponse().getContentAsString();

		List<?> codes = parse(body).read("$.data[*].code", List.class);
		assertTrue(codes.contains("ADMIN"));
		assertTrue(codes.contains("AGENT"));
		assertTrue(codes.contains("BAIL"));
		assertEquals(9, codes.size(), "les neuf rôles système seedés (B-13) sont exposés");

		// Le drapeau system protège les rôles seedés (B-07).
		assertTrue(body.contains("\"code\":\"ADMIN\""));
		assertTrue(body.contains("\"system\":true"));
	}

	@Test
	void createNormalizesTheCodeAndRejectsDuplicates() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());

		ResultActions result = mockMvc.perform(post(ROLES_URL)
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"code\":\" superviseur_terrain \",\"name\":\"Superviseur terrain\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.code").value("SUPERVISEUR_TERRAIN"))
				.andExpect(jsonPath("$.data.system").value(false))
				.andExpect(jsonPath("$.data.permissions").isArray());

		String body = result.andReturn().getResponse().getContentAsString();
		String id = parse(body).read("$.data.id", String.class);
		assertEquals(ROLES_URL + "/" + id, result.andReturn().getResponse().getHeader("Location"));
		flush();
		AuditEvent event = auditFor(RoleAdministrationService.ACTION_ROLE_CREATED, id);
		assertTrue(event.getAfterData().contains("SUPERVISEUR_TERRAIN"));

		// Code déjà utilisé (insensible à la casse grâce à la normalisation) : 409.
		mockMvc.perform(post(ROLES_URL)
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"code\":\"SUPERVISEUR_TERRAIN\",\"name\":\"Autre libellé\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));
	}

	@Test
	void createAndRoleCommandsRequireTheirPermissions() throws Exception {
		Organization own = support.newOrganization();
		String agentToken = login(support.newUserInOrganization(own, "AGENT").getEmail());

		mockMvc.perform(post(ROLES_URL)
						.header("Authorization", "Bearer " + agentToken)
						.contentType(JSON)
						.content("{\"code\":\"SANS_DROIT\",\"name\":\"Sans droit\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

		UUID adminRoleId = roleRepository.findByCode("ADMIN").orElseThrow().getId();
		mockMvc.perform(patch(ROLES_URL + "/" + adminRoleId)
						.header("Authorization", "Bearer " + agentToken)
						.contentType(JSON)
						.content("{\"name\":\"Piraté\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(put(ROLES_URL + "/" + adminRoleId + "/permissions")
						.header("Authorization", "Bearer " + agentToken)
						.contentType(JSON)
						.content("{\"permissionCodes\":[]}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void detailReturnsPermissionsAndUnknownRoleIsA404() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		Role admin = roleRepository.findByCode("ADMIN").orElseThrow();

		mockMvc.perform(get(ROLES_URL + "/" + admin.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.code").value("ADMIN"))
				.andExpect(jsonPath("$.data.system").value(true))
				.andExpect(jsonPath("$.data.version").isNotEmpty())
				.andExpect(jsonPath("$.data.permissions[?(@ == 'role:update_permissions')]").isNotEmpty())
				.andExpect(jsonPath("$.data.permissions[?(@ == 'user:read')]").isNotEmpty());

		mockMvc.perform(get(ROLES_URL + "/" + UUID.randomUUID()).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	// ---------------------------------------------------------------------
	// Modification du libellé (U-06)
	// ---------------------------------------------------------------------

	@Test
	void patchUpdatesNameAndDescription() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		Role custom = roleRepository.save(new Role("PATCHABLE", "Libellé initial", null, false));

		mockMvc.perform(patch(ROLES_URL + "/" + custom.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"name\":\"Libellé corrigé\",\"description\":\"Description\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Libellé corrigé"))
				.andExpect(jsonPath("$.data.description").value("Description"))
				.andExpect(jsonPath("$.data.code").value("PATCHABLE"));

		flush();
		AuditEvent event = auditFor(RoleAdministrationService.ACTION_ROLE_UPDATED, custom.getId().toString());
		assertTrue(event.getAfterData().contains("name"));
		assertTrue(event.getAfterData().contains("description"));
	}

	@Test
	void patchRejectsUnknownEmptyAndCodePayloads() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		Role custom = roleRepository.save(new Role("STRICT", "Libellé", null, false));

		// Champ inconnu (dont le code, immuable) : refus.
		mockMvc.perform(patch(ROLES_URL + "/" + custom.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"code\":\"PIRATAGE\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").isNotEmpty());

		// Payload vide : refus.
		mockMvc.perform(patch(ROLES_URL + "/" + custom.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		// Libellé vide : refus.
		mockMvc.perform(patch(ROLES_URL + "/" + custom.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"name\":\" \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("name"));

		flush();
		assertEquals("STRICT", roleRepository.findById(custom.getId()).orElseThrow().getCode());
		assertEquals("Libellé", roleRepository.findById(custom.getId()).orElseThrow().getName());
	}

	@Test
	void patchProtectsSystemRolesAndHonoursIfMatch() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		Role systemRole = roleRepository.findByCode("AGENT").orElseThrow();
		Role custom = roleRepository.save(new Role("VERSIONNABLE", "Avant", null, false));

		// B-07/N-08 : un rôle système n'est jamais modifiable.
		mockMvc.perform(patch(ROLES_URL + "/" + systemRole.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"name\":\"Modifié\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));

		String detail = mockMvc.perform(get(ROLES_URL + "/" + custom.getId())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		long version = parse(detail).read("$.data.version", Long.class);

		mockMvc.perform(patch(ROLES_URL + "/" + custom.getId())
						.header("Authorization", "Bearer " + token)
						.header("If-Match", String.valueOf(version + 5))
						.contentType(JSON)
						.content("{\"name\":\"Concurrent\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));

		mockMvc.perform(patch(ROLES_URL + "/" + custom.getId())
						.header("Authorization", "Bearer " + token)
						.header("If-Match", String.valueOf(version))
						.contentType(JSON)
						.content("{\"name\":\"Apres\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Apres"));
	}

	// ---------------------------------------------------------------------
	// Remplacement des permissions (U-07, N-06)
	// ---------------------------------------------------------------------

	@Test
	void replacePermissionsIsAtomicAuditedAndBumpsHolders() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User holder = support.newUserInOrganization(own, null);
		Role custom = roleRepository.save(new Role("REMPLACABLE", "À remplacer", null, false));
		custom.addPermission(permission("reference:read"));
		roleRepository.save(custom);
		assignmentRepository.save(new UserRoleAssignment(holder, custom, own, null, null, null, null, null, null));
		String token = login(admin.getEmail());
		long holderAuthzBefore = holder.getAuthzVersion();

		// Remplacement complet : la nouvelle liste devient la seule.
		mockMvc.perform(put(ROLES_URL + "/" + custom.getId() + "/permissions")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"permissionCodes\":[\"user:read\",\"role:read\"]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.permissions").isArray())
				.andExpect(jsonPath("$.data.permissions.length()").value(2))
				.andExpect(jsonPath("$.data.permissions[0]").value("role:read"))
				.andExpect(jsonPath("$.data.permissions[1]").value("user:read"));

		flush();
		assertEquals(holderAuthzBefore + 1, holder.getAuthzVersion());
		AuditEvent event = auditFor(RoleAdministrationService.ACTION_ROLE_PERMISSIONS_UPDATED,
				custom.getId().toString());
		assertEquals("{\"permissionCodes\":[\"reference:read\"]}", event.getBeforeData());
		assertEquals("{\"permissionCodes\":[\"role:read\",\"user:read\"]}", event.getAfterData());

		// Second remplacement : un seul droit, l'autre disparaît.
		mockMvc.perform(put(ROLES_URL + "/" + custom.getId() + "/permissions")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"permissionCodes\":[\"user:read\"]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.permissions.length()").value(1))
				.andExpect(jsonPath("$.data.permissions[0]").value("user:read"));

		// Liste vide autorisée : aucun droit.
		mockMvc.perform(put(ROLES_URL + "/" + custom.getId() + "/permissions")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"permissionCodes\":[]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.permissions.length()").value(0));
	}

	@Test
	void replacePermissionsRejectsUnknownCodesAndProtectsSystemRoles() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		Role custom = roleRepository.save(new Role("INCHANGE", "Inchangé", null, false));
		custom.addPermission(permission("reference:read"));
		roleRepository.save(custom);

		mockMvc.perform(put(ROLES_URL + "/" + custom.getId() + "/permissions")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"permissionCodes\":[\"user:read\",\"droit:fantome\"]}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("permissionCodes"))
				.andExpect(jsonPath("$.fieldErrors[0].message").value("permission inconnue : droit:fantome"));

		flush();
		// Rien n'a changé : remplacement atomique.
		Role reloaded = roleRepository.findById(custom.getId()).orElseThrow();
		assertEquals(1, reloaded.getPermissions().size());
		assertEquals("reference:read", reloaded.getPermissions().iterator().next().getCode());

		// Code invalide dans la liste : refus.
		mockMvc.perform(put(ROLES_URL + "/" + custom.getId() + "/permissions")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"permissionCodes\":[\" \"]}"))
				.andExpect(status().isBadRequest());

		// B-07 : rôle système protégé.
		UUID adminRoleId = roleRepository.findByCode("ADMIN").orElseThrow().getId();
		mockMvc.perform(put(ROLES_URL + "/" + adminRoleId + "/permissions")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"permissionCodes\":[]}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));
	}

	// ---------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------

	private Permission permission(String code) {
		return permissionRepository.findByCode(code).orElseThrow();
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL)
						.contentType(JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		flush();
		return parse(body).read("$.data.accessToken", String.class);
	}

	private AuditEvent auditFor(String action, String entityId) {
		List<AuditEvent> events = auditEventRepository.findByAction(action).stream()
				.filter(event -> entityId.equals(event.getEntityId()))
				.toList();
		assertEquals(1, events.size(), "un seul événement " + action + " attendu pour " + entityId);
		return events.get(0);
	}

	/** Force le flush Hibernate avant toute assertion JDBC brute. */
	private void flush() {
		entityManager.flush();
	}
}
