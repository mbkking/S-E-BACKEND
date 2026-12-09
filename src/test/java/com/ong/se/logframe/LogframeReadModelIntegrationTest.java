// Test de non-régression M2 : la lecture d'un cadre logique contenant des
// résultats ne doit pas échouer après la fermeture de la transaction
// (open-in-view=false). Ce test n'est volontairement pas @Transactional afin de
// reproduire le cycle réel requête -> commit -> sérialisation Jackson.
package com.ong.se.logframe;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.ong.se.identity.AuthTestSupport;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.support.PostgresIntegrationTest;

/**
 * Reproduit le bug remonté par le frontend : avec `spring.jpa.open-in-view=false`,
 * les collections `@ElementCollection` (indicatorIds, riskIds) étaient exposées
 * telles quelles dans les DTO. Jackson les sérialisait après le commit, ce qui
 * levait une LazyInitializationException (HTTP 500) dès qu'un cadre logique
 * contenait un résultat.
 */
@AutoConfigureMockMvc
class LogframeReadModelIntegrationTest extends PostgresIntegrationTest {

	private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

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
	private ProjectRefRepository projectRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private User actor;
	private ProjectRef project;
	private String token;

	@BeforeEach
	void setUp() throws Exception {
		AuthTestSupport support = new AuthTestSupport(organizationRepository, userRepository, roleRepository,
				assignmentRepository, passwordEncoder);
		actor = support.newOperationalUser();
		Organization organization = actor.getOrganization();
		token = login(actor.getEmail());
		project = projectRepository.save(new ProjectRef(organization, "P-LAZY-" + suffix(),
				"Projet régression lecture cadre logique"));
	}

	@Test
	void logframeContainingResultsIsReadableAfterTransactionCommit() throws Exception {
		String logframeId = createLogframe();
		String indicatorId = UUID.randomUUID().toString();
		String riskId = UUID.randomUUID().toString();

		String created = mockMvc.perform(post("/api/v1/logframes/" + logframeId + "/results")
						.header("Authorization", "Bearer " + token).contentType(JSON)
						.content("{\"level\":\"IMPACT\",\"code\":\"IMP1\",\"title\":\"Impact\","
								+ "\"indicatorIds\":[\"" + indicatorId + "\"],"
								+ "\"riskIds\":[\"" + riskId + "\"]}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		String resultId = JsonPath.parse(created).read("$.data.results[0].id", String.class);

		// GET /logframes/{id} : le DTO doit contenir les copies détachées des
		// collections, pas les PersistentSet Hibernate.
		mockMvc.perform(get("/api/v1/logframes/" + logframeId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results.length()").value(1))
				.andExpect(jsonPath("$.data.results[0].indicatorIds[0]").value(indicatorId))
				.andExpect(jsonPath("$.data.results[0].riskIds[0]").value(riskId));

		// GET /logframes/{id}/diagram : même contrainte sur la map de nœuds.
		mockMvc.perform(get("/api/v1/logframes/" + logframeId + "/diagram")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results[0].indicatorIds[0]").value(indicatorId))
				.andExpect(jsonPath("$.data.results[0].riskIds[0]").value(riskId));

		// GET /logframes/{id}/theory-of-change : construit à partir de LogframeView.
		mockMvc.perform(get("/api/v1/logframes/" + logframeId + "/theory-of-change")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results[0].indicatorIds[0]").value(indicatorId))
				.andExpect(jsonPath("$.data.results[0].riskIds[0]").value(riskId));

		// GET /results/{id} : vue unitaire d'un résultat.
		mockMvc.perform(get("/api/v1/results/" + resultId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.indicatorIds[0]").value(indicatorId))
				.andExpect(jsonPath("$.data.riskIds[0]").value(riskId));

		// PATCH /results/{id} : renvoie la vue complète du cadre logique.
		mockMvc.perform(patch("/api/v1/results/" + resultId).header("Authorization", "Bearer " + token)
						.contentType(JSON).content("{\"description\":\"Description mise à jour\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results[0].indicatorIds[0]").value(indicatorId))
				.andExpect(jsonPath("$.data.results[0].riskIds[0]").value(riskId));
	}

	private String createLogframe() throws Exception {
		String body = mockMvc.perform(post("/api/v1/projects/" + project.getId() + "/logframes")
						.header("Authorization", "Bearer " + token).contentType(JSON)
						.content("{\"title\":\"Cadre logique régression\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.id", String.class);
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}
}
