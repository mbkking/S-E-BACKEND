// Classe Java RoleAssignmentIntegrationTest du backend S&E.
package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import com.ong.se.identity.application.RoleAssignmentService;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

@AutoConfigureMockMvc
@Transactional
class RoleAssignmentIntegrationTest extends PostgresIntegrationTest {

	private static final String USERS_URL = "/api/v1/users";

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
	private ProjectRefRepository projectRepository;

	@Autowired
	private RegionRepository regionRepository;

	@Autowired
	private AuditEventRepository auditEventRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	@Test
	void assignCreatesTheAssignmentAndBumpsAuthorizationVersion() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, null);
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		String token = login(admin.getEmail());
		long authzBefore = target.getAuthzVersion();

		ResultActions result = mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.roleCode").value("AGENT"))
				.andExpect(jsonPath("$.data.organizationId").value(own.getId().toString()))
				.andExpect(jsonPath("$.data.regionId").doesNotExist());

		String body = result.andReturn().getResponse().getContentAsString();
		String assignmentId = parse(body).read("$.data.assignmentId", String.class);
		assertNotNull(assignmentId);
		assertEquals(USERS_URL + "/" + target.getId(), result.andReturn().getResponse().getHeader("Location"));

		flush();
		UserRoleAssignment assignment = assignmentRepository.findById(UUID.fromString(assignmentId)).orElseThrow();
		assertEquals(target.getId(), assignment.getUser().getId());
		assertEquals(agent.getId(), assignment.getRole().getId());
		assertEquals(admin.getId(), assignment.getAssignedBy());
		assertEquals(authzBefore + 1, target.getAuthzVersion());

		AuditEvent event = auditFor(RoleAssignmentService.ACTION_ROLE_ASSIGNED, target.getId().toString());
		assertEquals("SUCCESS", event.getOutcome());
		assertTrue(event.getAfterData().contains("AGENT"));
	}

	@Test
	void assignRejectsDuplicatesUnknownRolesAndUnknownUsers() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, null);
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		String token = login(admin.getEmail());
		String payload = "{\"roleId\":\"" + agent.getId() + "\"}";

		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token).contentType(JSON).content(payload))
				.andExpect(status().isCreated());
		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token).contentType(JSON).content(payload))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));

		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"roleId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));

		mockMvc.perform(post(USERS_URL + "/" + UUID.randomUUID() + "/roles")
						.header("Authorization", "Bearer " + token).contentType(JSON).content(payload))
				.andExpect(status().isNotFound());
	}

	@Test
	void assignOutsideThePerimeterOfTheActorIsA404() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		Organization foreign = support.newOrganization();
		User target = support.newUserInOrganization(foreign, null);
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		String token = login(admin.getEmail());

		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void assignRejectsMultipleZoneLevelsAndForeignProjects() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, null);
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		String token = login(admin.getEmail());

		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\",\"regionId\":\"" + UUID.randomUUID()
								+ "\",\"departmentId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("zone"));

		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\",\"projectId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("projectId"));

		Organization foreign = support.newOrganization();
		ProjectRef foreignProject = projectRepository
				.save(new ProjectRef(foreign, "P-ETR-" + suffix(), "Projet étranger"));
		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\",\"projectId\":\"" + foreignProject.getId()
								+ "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("projectId"));
	}

	@Test
	void assignRequiresZoneCoverageOfTheActor() throws Exception {
		Region region = regionRepository.save(new Region("R-A-" + suffix(), "Région A"));
		Region otherRegion = regionRepository.save(new Region("R-B-" + suffix(), "Région B"));
		Organization own = support.newOrganization();
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		Role adminRole = roleRepository.findByCode("ADMIN").orElseThrow();

		// B14 : un administrateur au périmètre « organisation » (affectation sans
		// projet ni zone) couvre toutes les zones et peut affecter un rôle limité à
		// une région.
		User targetWide = support.newUserInOrganization(own, null);
		User wideAdmin = support.newUserInOrganization(own, "ADMIN");
		String wideToken = login(wideAdmin.getEmail());
		mockMvc.perform(post(USERS_URL + "/" + targetWide.getId() + "/roles")
						.header("Authorization", "Bearer " + wideToken)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\",\"regionId\":\"" + region.getId() + "\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.regionId").value(region.getId().toString()))
				.andExpect(jsonPath("$.data.roleCode").value("AGENT"));

		// Administrateur limité à la région : il couvre cette région.
		User targetScoped = support.newUserInOrganization(own, null);
		User scopedAdmin = support.newUserInOrganization(own, null);
		assignmentRepository.save(new UserRoleAssignment(scopedAdmin, adminRole, own, null, region, null, null, null,
				null));
		String scopedToken = login(scopedAdmin.getEmail());

		mockMvc.perform(post(USERS_URL + "/" + targetScoped.getId() + "/roles")
						.header("Authorization", "Bearer " + scopedToken)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\",\"regionId\":\"" + region.getId() + "\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.regionId").value(region.getId().toString()))
				.andExpect(jsonPath("$.data.roleCode").value("AGENT"));

		// Administrateur limité à une autre région : la zone reste hors périmètre.
		User targetOut = support.newUserInOrganization(own, null);
		User otherRegionAdmin = support.newUserInOrganization(own, null);
		assignmentRepository.save(new UserRoleAssignment(otherRegionAdmin, adminRole, own, null, otherRegion, null,
				null, null, null));
		String otherRegionToken = login(otherRegionAdmin.getEmail());

		mockMvc.perform(post(USERS_URL + "/" + targetOut.getId() + "/roles")
						.header("Authorization", "Bearer " + otherRegionToken)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\",\"regionId\":\"" + region.getId() + "\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void revokeRemovesTheAssignmentAndBumpsAuthorizationVersion() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, null);
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		String token = login(admin.getEmail());

		String body = mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String assignmentId = parse(body).read("$.data.assignmentId", String.class);
		long authzAfterAssign = target.getAuthzVersion();

		mockMvc.perform(delete(USERS_URL + "/" + target.getId() + "/roles/" + assignmentId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").doesNotExist())
				.andExpect(jsonPath("$.meta.requestId").isNotEmpty());

		flush();
		assertFalse(assignmentRepository.findById(UUID.fromString(assignmentId)).isPresent());
		assertEquals(authzAfterAssign + 1, target.getAuthzVersion());

		List<AuditEvent> events = auditEventRepository.findByAction(RoleAssignmentService.ACTION_ROLE_REVOKED)
				.stream().filter(event -> target.getId().toString().equals(event.getEntityId())).toList();
		assertEquals(1, events.size());
		assertEquals("SUCCESS", events.get(0).getOutcome());
		assertTrue(events.get(0).getBeforeData().contains("AGENT"));

		mockMvc.perform(delete(USERS_URL + "/" + target.getId() + "/roles/" + assignmentId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void revokeOfUnknownOrForeignAssignmentIsA404() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, null);
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		String token = login(admin.getEmail());
		String body = mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String assignmentId = parse(body).read("$.data.assignmentId", String.class);

		mockMvc.perform(delete(USERS_URL + "/" + target.getId() + "/roles/" + UUID.randomUUID())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));

		User other = support.newUserInOrganization(own, null);
		mockMvc.perform(delete(USERS_URL + "/" + other.getId() + "/roles/" + assignmentId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void assignmentCommandsRequireTheirOwnPermissions() throws Exception {
		Organization own = support.newOrganization();
		User target = support.newUserInOrganization(own, null);
		User other = support.newUserInOrganization(own, null);
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		String agentToken = login(support.newUserInOrganization(own, "AGENT").getEmail());

		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/roles")
						.header("Authorization", "Bearer " + agentToken)
						.contentType(JSON)
						.content("{\"roleId\":\"" + agent.getId() + "\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

		mockMvc.perform(delete(USERS_URL + "/" + other.getId() + "/roles/" + UUID.randomUUID())
						.header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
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

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private void flush() {
		entityManager.flush();
	}
}
