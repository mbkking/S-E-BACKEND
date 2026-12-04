// Test d'integration M4 : formulaires, soumissions, workflow, sync.
package com.ong.se.collection;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.ong.se.identity.AuthTestSupport;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CollectionIntegrationTest extends PostgresIntegrationTest {

 @Autowired private MockMvc mockMvc;
 @Autowired private OrganizationRepository organizationRepository;
 @Autowired private UserRepository userRepository;
 @Autowired private RoleRepository roleRepository;
 @Autowired private UserRoleAssignmentRepository assignmentRepository;
 @Autowired private PasswordEncoder passwordEncoder;
 @Autowired private ProjectRefRepository projectRepository;

 private String tokenA;
 private String tokenB;
 private AuthTestSupport support;
 private ProjectRef project;

 @BeforeEach
 void setUp() throws Exception {
  support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
  var adminA = support.newUserWithRole("ADMIN");
  Organization org = adminA.getOrganization();
  tokenA = login(adminA.getEmail());
  var adminB = support.newUserInOrganization(org, "ADMIN");
  tokenB = login(adminB.getEmail());
  project = projectRepository.save(new ProjectRef(org, "P-" + UUID.randomUUID().toString().substring(0, 6), "Projet M4"));
 }

 @Test
 void formSubmissionAndSyncFlow() throws Exception {
  String formBody = "{\"projectId\":\"" + project.getId() + "\",\"code\":\"F1\",\"title\":\"Formulaire 1\"}";
  String createdForm = mockMvc.perform(post("/api/v1/forms").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content(formBody))
    .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("DRAFT"))
    .andReturn().getResponse().getContentAsString();
  String formId = JsonPath.parse(createdForm).read("$.data.id", String.class);

  mockMvc.perform(post("/api/v1/forms/" + formId + "/questions").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"questionId\":\"q1\",\"type\":\"TEXTE\",\"label\":\"Nom\",\"required\":true}"))
    .andExpect(status().isOk());

  mockMvc.perform(post("/api/v1/forms/" + formId + "/validate").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk());

  String published = mockMvc.perform(post("/api/v1/forms/" + formId + "/publish").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.versionNumber").value(1))
    .andReturn().getResponse().getContentAsString();
  String formVersionId = JsonPath.parse(published).read("$.data.id", String.class);

  UUID clientUuid = UUID.randomUUID();
  String subBody = "{\"formId\":\"" + formId + "\",\"clientUuid\":\"" + clientUuid + "\",\"formVersionId\":\"" + formVersionId + "\",\"payloadJson\":\"{\\\"answers\\\":[{\\\"questionId\\\":\\\"q1\\\",\\\"value\\\":\\\"ok\\\"}]}\"}";
  String createdSub = mockMvc.perform(post("/api/v1/submissions").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content(subBody))
    .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("DRAFT"))
    .andReturn().getResponse().getContentAsString();
  String subId = JsonPath.parse(createdSub).read("$.data.id", String.class);

  mockMvc.perform(post("/api/v1/submissions/" + subId + "/submit").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SOUMISE"));

  mockMvc.perform(post("/api/v1/submissions/" + subId + "/validate-supervisor").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VALIDEE_SUPERVISEUR"));

  mockMvc.perform(post("/api/v1/submissions/" + subId + "/validate").header("Authorization", "Bearer " + tokenB))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VALIDEE"));

  mockMvc.perform(get("/api/v1/submissions/" + subId + "/history").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").isNumber());

  UUID syncClient = UUID.randomUUID();
  String syncBody = "{\"deviceId\":\"" + UUID.randomUUID() + "\",\"items\":[{\"clientUuid\":\"" + syncClient + "\",\"formId\":\"" + formId + "\",\"formVersionId\":\"" + formVersionId + "\",\"projectId\":\"" + project.getId() + "\",\"payloadJson\":\"{\\\"answers\\\":[]}\"}]}";
  mockMvc.perform(post("/api/v1/sync/batch").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content(syncBody))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].status").value("ACCEPTED"));

  mockMvc.perform(post("/api/v1/sync/batch").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content(syncBody))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].status").value("DUPLICATE"));
 }

 private String login(String email) throws Exception {
  String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
    .content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  return JsonPath.parse(body).read("$.data.accessToken", String.class);
 }

 @Test
 void formLifecycleArchiveExpireReactivate() throws Exception {
  String createdForm = mockMvc.perform(post("/api/v1/forms").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"F-LC\",\"title\":\"Form lifecycle\"}"))
    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  String formId = JsonPath.parse(createdForm).read("$.data.id", String.class);

  mockMvc.perform(post("/api/v1/forms/" + formId + "/questions").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"questionId\":\"q1\",\"type\":\"TEXT\",\"label\":\"Nom\",\"required\":true}"))
    .andExpect(status().isOk());

  mockMvc.perform(post("/api/v1/forms/" + formId + "/publish").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.versionNumber").value(1));

  mockMvc.perform(get("/api/v1/forms/" + formId + "/status").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"));

  mockMvc.perform(post("/api/v1/forms/" + formId + "/archive").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"fin\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ARCHIVED"));

  mockMvc.perform(post("/api/v1/forms/" + formId + "/reactivate").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"reprise\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"));

  mockMvc.perform(post("/api/v1/forms/" + formId + "/expire").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"expiresAt\":\"2020-01-01T00:00:00Z\",\"reason\":\"expire\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("EXPIRED"));
 }

 @Test
 void formListRequiresPermission() throws Exception {
  String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
  mockMvc.perform(get("/api/v1/forms").header("Authorization", "Bearer " + noPermToken))
    .andExpect(status().isForbidden());
 }
    @Test
    void formLifecycleRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/forms/00000000-0000-0000-0000-000000000000/archive")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

}
