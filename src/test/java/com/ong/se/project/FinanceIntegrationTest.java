// Test d'integration M1/A2.10 : chaine financiere complete (lot 5A : B31-B36).
package com.ong.se.project;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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
import com.ong.se.project.domain.Donor;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.support.PostgresIntegrationTest;

@AutoConfigureMockMvc
class FinanceIntegrationTest extends PostgresIntegrationTest {

	private static final String PROJECTS = "/api/v1/projects";

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private DonorRepository donorRepository;

	private AuthTestSupport support;
	private String token;
	private Organization org;
	private Donor donor;

	private String projectId;
	private String componentId;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
		User operational = support.newOperationalUser();
		org = operational.getOrganization();
		token = login(operational.getEmail());
		donor = donorRepository.save(new Donor(org, "D-" + UUID.randomUUID().toString().substring(0, 6), "Donor"));
		this.projectId = createProject("PRJ-FIN", 1000);
		this.componentId = createComponent(projectId, "C1", 1000);
	}

	@Test
	void conventionsWithTranchesAreCreatedAndExposed() throws Exception {
		String conventionId = createConvention("CONV-1", new BigDecimal("1000"), new BigDecimal("600"));

		mockMvc.perform(get(PROJECTS + "/" + projectId + "/finances/funders").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].id").value(conventionId))
				.andExpect(jsonPath("$.data[0].agreementRef").value("CONV-1"))
				.andExpect(jsonPath("$.data[0].amount").value(1000.0))
				.andExpect(jsonPath("$.data[0].tranches.length()").value(1))
				.andExpect(jsonPath("$.data[0].tranches[0].amount").value(600.0));

		String over = "{\"referenceId\":\"" + donor.getId() + "\",\"agreementRef\":\"CONV-2\",\"amount\":100,"
				+ "\"currency\":\"XOF\",\"startDate\":\"2027-01-01\",\"endDate\":\"2027-12-31\","
				+ "\"tranches\":[{\"label\":\"Trop\",\"expectedDate\":\"2027-02-01\",\"amount\":600}]}";
		mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/funders").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(over))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void lineAmountRevisionRequiresReasonAndReallocationMovesBudget() throws Exception {
		String lineId = createLine("LB-001", "Personnel", componentId, null, new BigDecimal("1000"));

		mockMvc.perform(patch(PROJECTS + "/" + projectId + "/finances/lines/" + lineId).header("Authorization", "Bearer " + token)
						.header("If-Match", "1").contentType(MediaType.APPLICATION_JSON).content(
								"{\"code\":\"LB-001\",\"label\":\"Personnel\",\"category\":\"personnel\",\"structureId\":\""
										+ componentId + "\",\"funderId\":\"\",\"currency\":\"XOF\",\"amount\":1200}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		mockMvc.perform(patch(PROJECTS + "/" + projectId + "/finances/lines/" + lineId).header("Authorization", "Bearer " + token)
						.header("If-Match", "1").contentType(MediaType.APPLICATION_JSON).content(
								"{\"code\":\"LB-001\",\"label\":\"Personnel\",\"category\":\"personnel\",\"structureId\":\""
										+ componentId + "\",\"funderId\":\"\",\"currency\":\"XOF\",\"amount\":1200,"
										+ "\"reason\":\"Versement supplementaire\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.amount").value(1200.0))
				.andExpect(jsonPath("$.data.revision").value(2));

		String secondLineId = createLine("LB-002", "training", componentId, null, new BigDecimal("400"));
		mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/reallocations").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(
								"{\"fromLineId\":\"" + lineId + "\",\"toLineId\":\"" + secondLineId + "\",\"amount\":100,"
										+ "\"reason\":\"Recentrage\"}"))
				.andExpect(status().isOk());

		mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/reallocations").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(
								"{\"fromLineId\":\"" + lineId + "\",\"toLineId\":\"" + secondLineId + "\",\"amount\":99999,"
										+ "\"reason\":\"Depassement\"}"))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.code").value("BUDGET_OVERFLOW"));
	}

	@Test
	void commitmentSettledAndExpenseDecisionUpdateFinances() throws Exception {
		String lineId = createLine("LB-001", "Personnel", componentId, null, new BigDecimal("1000"));
		String commitmentId = createCommitment(lineId, new BigDecimal("400"));

		mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/commitments/" + commitmentId + "/status")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"settled\",\"reason\":\"Bon de commande signe\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("settled"));

		String expenseId = createExpense(lineId, commitmentId, new BigDecimal("150"));

		mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/expenses/" + expenseId + "/decision")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"decision\":\"validated\",\"comment\":\"Piece auditee\"}"))
				.andExpect(status().isForbidden());

		User director = support.newUserInOrganization(org, "DIR");
		String directorToken = login(director.getEmail());
		mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/expenses/" + expenseId + "/decision")
						.header("Authorization", "Bearer " + directorToken).contentType(MediaType.APPLICATION_JSON)
						.content("{\"decision\":\"validated\",\"comment\":\"Piece auditee\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("validated"));
	}

	@Test
	void expenseOverrunRequiresJustification() throws Exception {
		String lineId = createLine("LB-001", "Personnel", componentId, null, new BigDecimal("100"));

		String body = "{\"reference\":\"DEP-001\",\"date\":\"2027-04-01\",\"payee\":\"Beneficiaire\",\"description\":\"Depense\","
				+ "\"lineId\":\"" + lineId + "\",\"activityId\":\"\",\"commitmentId\":\"\","
				+ "\"amount\":150,\"evidenceUrl\":\"https://example.com/piece.pdf\",\"overrunReason\":\"\"}";
		mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/expenses").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void financeAccessRequiresBudgetPermission() throws Exception {
		User agent = support.newUserInOrganization(org, "AGENT");
		String agentToken = login(agent.getEmail());

		mockMvc.perform(get(PROJECTS + "/" + projectId + "/finances").header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(get(PROJECTS + "/" + projectId + "/finances").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.funders").exists())
				.andExpect(jsonPath("$.data.lines").exists())
				.andExpect(jsonPath("$.data.commitments").exists())
				.andExpect(jsonPath("$.data.expenses").exists());
	}

	private String createConvention(String agreementRef, BigDecimal amount, BigDecimal trancheAmount) throws Exception {
		String body = "{\"referenceId\":\"" + donor.getId() + "\",\"agreementRef\":\"" + agreementRef + "\",\"amount\":"
				+ amount + ",\"currency\":\"XOF\",\"startDate\":\"2027-01-01\",\"endDate\":\"2027-12-31\","
				+ "\"tranches\":[{\"label\":\"Tranche 1\",\"expectedDate\":\"2027-02-01\",\"amount\":" + trancheAmount
				+ ",\"receivedDate\":\"\"}]}";
		String response = mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/funders").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(response).read("$.data.id", String.class);
	}

	private String createLine(String code, String category, String structureId, String funderId, BigDecimal amount)
			throws Exception {
		String body = "{\"code\":\"" + code + "\",\"label\":\"Ligne " + code + "\",\"category\":\"" + category
				+ "\",\"structureId\":\"" + structureId + "\",\"funderId\":\"" + (funderId == null ? "" : funderId)
				+ "\",\"currency\":\"XOF\",\"amount\":" + amount + "}";
		String response = mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/lines").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(response).read("$.data.id", String.class);
	}

	private String createCommitment(String lineId, BigDecimal amount) throws Exception {
		String body = "{\"reference\":\"ENG-001\",\"supplier\":\"Fournisseur\",\"description\":\"Engagement\","
				+ "\"lineId\":\"" + lineId + "\",\"activityId\":\"\",\"amount\":" + amount + ",\"date\":\"2027-03-01\"}";
		String response = mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/commitments").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(response).read("$.data.id", String.class);
	}

	private String createExpense(String lineId, String commitmentId, BigDecimal amount) throws Exception {
		String body = "{\"reference\":\"DEP-001\",\"date\":\"2027-04-01\",\"payee\":\"Beneficiaire\",\"description\":\"Depense\","
				+ "\"lineId\":\"" + lineId + "\",\"activityId\":\"\",\"commitmentId\":\"" + commitmentId + "\","
				+ "\"amount\":" + amount + ",\"evidenceUrl\":\"https://example.com/piece.pdf\",\"overrunReason\":\"\"}";
		String response = mockMvc.perform(post(PROJECTS + "/" + projectId + "/finances/expenses").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(response).read("$.data.id", String.class);
	}

	private String createProject(String code, int budget) throws Exception {
		String body = "{\"code\":\"" + code + "\",\"name\":\"Projet\",\"donorId\":\"" + donor.getId() + "\",\"budget\":"
				+ budget + ",\"currency\":\"XOF\",\"startDate\":\"2027-01-01\",\"endDate\":\"2027-12-31\","
				+ "\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
		String created = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(created).read("$.data.id", String.class);
	}

	private String createComponent(String projectId, String code, int budget) throws Exception {
		String response = mockMvc.perform(post(PROJECTS + "/" + projectId + "/components").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"" + code + "\",\"name\":\"Composante " + code + "\",\"budget\":" + budget + "}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(response).read("$.data.id", String.class);
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}
}
