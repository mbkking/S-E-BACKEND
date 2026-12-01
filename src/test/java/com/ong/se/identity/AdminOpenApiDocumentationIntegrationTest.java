package com.ong.se.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import com.jayway.jsonpath.JsonPath;

/**
 * E6 — OpenAPI (N-09) : les quinze endpoints d'administration des utilisateurs,
 * rôles et permissions doivent être documentés avec un résumé, des codes de
 * réponse, les paramètres des listes, des exemples de schéma et la sécurité
 * {@code bearerAuth} posée par défaut.
 */
@AutoConfigureMockMvc
@Transactional
class AdminOpenApiDocumentationIntegrationTest extends PostgresIntegrationTest {

	private static final String DOCS_URL = "/v3/api-docs";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private OrganizationRepository organizationRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRoleAssignmentRepository assignmentRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	@Test
	void everyAdminEndpointIsDocumented() throws Exception {
		Map<String, Object> paths = pathsFromDocs();
		// GET /users
		operation(paths, "/api/v1/users", "get");
		// POST /users
		operation(paths, "/api/v1/users", "post");
		// GET /users/{userId}
		operation(paths, "/api/v1/users/{userId}", "get");
		// PATCH /api/v1/users/{userId}
		operation(paths, "/api/v1/users/{userId}", "patch");
		// POST /api/v1/users/{userId}/activate
		operation(paths, "/api/v1/users/{userId}/activate", "post");
		// POST /api/v1/users/{userId}/deactivate
		operation(paths, "/api/v1/users/{userId}/deactivate", "post");
		// POST /api/v1/users/{userId}/unlock
		operation(paths, "/api/v1/users/{userId}/unlock", "post");
		// POST /api/v1/users/{userId}/roles
		operation(paths, "/api/v1/users/{userId}/roles", "post");
		// DELETE /api/v1/users/{userId}/roles/{assignmentId}
		operation(paths, "/api/v1/users/{userId}/roles/{assignmentId}", "delete");
		// GET /roles
		operation(paths, "/api/v1/roles", "get");
		// POST /roles
		operation(paths, "/api/v1/roles", "post");
		// GET /api/v1/roles/{roleId}
		operation(paths, "/api/v1/roles/{roleId}", "get");
		// PATCH /api/v1/roles/{roleId}
		operation(paths, "/api/v1/roles/{roleId}", "patch");
		// PUT /api/v1/roles/{roleId}/permissions
		operation(paths, "/api/v1/roles/{roleId}/permissions", "put");
		// GET /permissions
		operation(paths, "/api/v1/permissions", "get");
		// GET /audit
		operation(paths, "/api/v1/audit", "get");
		// GET /api/v1/audit/{eventId}
		operation(paths, "/api/v1/audit/{eventId}", "get");
	}

	@Test
	void documentedAdminEndpointsDeclareSecurityAndErrorResponses() throws Exception {
		Map<String, Object> paths = pathsFromDocs();

		Map<String, Object> usersGet = operation(paths, "/api/v1/users", "get");
		Map<String, Object> usersPost = operation(paths, "/api/v1/users", "post");
		Map<String, Object> rolesPermissionsPut = operation(paths, "/api/v1/roles/{roleId}/permissions", "put");

		// GET /users : opération authentifiée, codes 200/400/401/403.
		assertBearerSecurity(usersGet);
		assertErrorCodes(usersGet, "200", "400", "401", "403");
		// POST /users : codes 201/400/401/403/404/409.
		assertErrorCodes(usersPost, "201", "400", "401", "403", "404", "409");
		// PUT /roles/{roleId}/permissions : codes 400/401/403/404/409.
		assertErrorCodes(rolesPermissionsPut, "400", "401", "403", "404", "409");
		// GET /audit : codes 200/400/401/403.
		Map<String, Object> auditList = operation(paths, "/api/v1/audit", "get");
		assertBearerSecurity(auditList);
		assertErrorCodes(auditList, "200", "400", "401", "403");
		// GET /audit/{eventId} : codes 200/401/403/404.
		Map<String, Object> auditDetail = operation(paths, "/api/v1/audit/{eventId}", "get");
		assertBearerSecurity(auditDetail);
		assertErrorCodes(auditDetail, "200", "401", "403", "404");
	}

	@Test
	void getUsersDeclaresItsQueryParameters() throws Exception {
		Map<String, Object> operation = operation(pathsFromDocs(), "/api/v1/users", "get");
		List<?> parameters = parametersOf(operation);
		List<String> names = new ArrayList<>();
		for (Object parameter : parameters) {
			Map<String, Object> item = (Map<String, Object>) parameter;
			names.add((String) item.get("name"));
		}
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("q"), "paramètre q attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("status"), "paramètre status attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("roleId"), "paramètre roleId attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("page"), "paramètre page attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("size"), "paramètre size attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("sort"), "paramètre sort attendu");
	}

	@Test
	void postUsersProvidesAnExampleForItsRequestBody() throws Exception {
		Map<String, Object> operation = operation(pathsFromDocs(), "/api/v1/users", "post");
		Map<String, Object> requestBody = object(operation, "requestBody");
		Map<String, Object> content = object(requestBody, "content");
		Map<String, Object> jsonContent = object(content, "application/json");
		Map<String, Object> examples = object(jsonContent, "examples");
		Map<String, Object> example = object(examples, "exemple");
		org.junit.jupiter.api.Assertions.assertNotNull(example.get("value"),
				"un exemple doit être fourni pour POST /users");
	}

	@Test
	void protectedAdminEndpointsRequireTheBearerScheme() throws Exception {
		Map<String, Object> usersGet = operation(pathsFromDocs(), "/api/v1/users", "get");
		Map<String, Object> rolesGet = operation(pathsFromDocs(), "/api/v1/roles", "get");
		Map<String, Object> permissionsGet = operation(pathsFromDocs(), "/api/v1/permissions", "get");
		org.junit.jupiter.api.Assertions.assertTrue(bearerSecurityOf(usersGet), "GET /users authentifié");
		org.junit.jupiter.api.Assertions.assertTrue(bearerSecurityOf(rolesGet), "GET /roles authentifié");
		org.junit.jupiter.api.Assertions.assertTrue(bearerSecurityOf(permissionsGet),
				"GET /permissions authentifié");
		Map<String, Object> auditList = operation(pathsFromDocs(), "/api/v1/audit", "get");
		org.junit.jupiter.api.Assertions.assertTrue(bearerSecurityOf(auditList), "GET /api/v1/audit authentifié");
	}

	@Test
	void getAuditDeclaresItsQueryParameters() throws Exception {
		Map<String, Object> operation = operation(pathsFromDocs(), "/api/v1/audit", "get");
		List<?> parameters = parametersOf(operation);
		List<String> names = new ArrayList<>();
		for (Object parameter : parameters) {
			Map<String, Object> item = (Map<String, Object>) parameter;
			names.add((String) item.get("name"));
		}
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("actorId"), "paramètre actorId attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("action"), "paramètre action attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("entityType"), "paramètre entityType attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("outcome"), "paramètre outcome attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("from"), "paramètre from attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("to"), "paramètre to attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("page"), "paramètre page attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("size"), "paramètre size attendu");
		org.junit.jupiter.api.Assertions.assertTrue(names.contains("sort"), "paramètre sort attendu");
	}

	// ---------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------

	private Map<String, Object> pathsFromDocs() throws Exception {
		String body = mockMvc.perform(get(DOCS_URL)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		Map<String, Object> root = (Map<String, Object>) JsonPath.parse(body).read("$", Object.class);
		return (Map<String, Object>) root.get("paths");
	}

	private Map<String, Object> operation(Map<String, Object> paths, String path, String method) {
		Map<String, Object> item = (Map<String, Object>) paths.get(path);
		org.junit.jupiter.api.Assertions.assertNotNull(item, "chemin documenté attendu : " + path);
		Map<String, Object> operation = (Map<String, Object>) item.get(method);
		org.junit.jupiter.api.Assertions.assertNotNull(operation, "opération " + method + " attendue sur " + path);
		org.junit.jupiter.api.Assertions.assertNotNull(operation.get("summary"),
				"résumé attendu pour " + method + " " + path);
		return operation;
	}

	private boolean bearerSecurityOf(Map<String, Object> operation) {
		List<?> security = (List<?>) operation.get("security");
		if (security == null) {
			return false;
		}
		for (Object requirement : security) {
			Map<String, Object> scopes = (Map<String, Object>) requirement;
			if (scopes.containsKey("bearerAuth")) {
				return true;
			}
		}
		return false;
	}

	private void assertBearerSecurity(Map<String, Object> operation) {
		org.junit.jupiter.api.Assertions.assertTrue(bearerSecurityOf(operation), "security bearerAuth attendu");
	}	private void assertErrorCodes(Map<String, Object> operation, String... codes) {
		Map<String, Object> responses = object(operation, "responses");
		for (String code : codes) {
			org.junit.jupiter.api.Assertions.assertTrue(responses.containsKey(code),
					"code de réponse " + code + " attendu : " + responses.keySet());
		}
	}

	private List<?> parametersOf(Map<String, Object> operation) {
		return (List<?>) operation.get("parameters");
	}

	private Map<String, Object> object(Map<String, Object> parent, String key) {
		Object value = parent.get(key);
		org.junit.jupiter.api.Assertions.assertNotNull(value, "clé attendue : " + key);
		return (Map<String, Object>) value;
	}
}
