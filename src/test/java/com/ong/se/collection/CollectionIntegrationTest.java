// Test d'integration M4 : formulaires, soumissions, workflow, sync.
package com.ong.se.collection;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.ong.se.identity.AuthTestSupport;
import com.ong.se.identity.domain.UserRoleAssignment;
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
  var adminA = support.newOperationalUser();
  Organization org = adminA.getOrganization();
  tokenA = login(adminA.getEmail());
  var adminB = support.newOperationalUserInOrganization(org);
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
  String syncBody = "{\"deviceId\":\"" + UUID.randomUUID() + "\",\"items\":[{\"clientUuid\":\"" + syncClient + "\",\"formId\":\"" + formId + "\",\"formVersionId\":\"" + formVersionId + "\",\"projectId\":\"" + project.getId() + "\",\"payloadJson\":\"{\\\"answers\\\":[{\\\"questionId\\\":\\\"q1\\\",\\\"value\\\":\\\"sync\\\"}]}\"}]}";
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

 @Test
 void uncoveredM4EndpointsNominalCoverage() throws Exception {
  // GET /forms (liste, 200 jamais teste), GET/PATCH detail, questions PATCH/DELETE, versions, offline-package.
  String formId = createForm(tokenA, "F-COV", project);
  mockMvc.perform(get("/api/v1/forms").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].id").value(formId));
  mockMvc.perform(get("/api/v1/forms/" + formId).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.code").value("F-COV"));
  mockMvc.perform(patch("/api/v1/forms/" + formId).header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Formule couverte\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("Formule couverte"));
  addQuestion(tokenA, formId, "q1");
  addQuestion(tokenA, formId, "q2");
  mockMvc.perform(patch("/api/v1/forms/" + formId + "/questions/q2").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"questionId\":\"q2\",\"type\":\"NOMBRE\",\"label\":\"Age (ans)\",\"required\":false}"))
    .andExpect(status().isOk());
  mockMvc.perform(delete("/api/v1/forms/" + formId + "/questions/q2").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk());
  String versionId = publishForm(tokenA, formId);
  mockMvc.perform(get("/api/v1/forms/" + formId + "/versions").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].versionNumber").value(1));
  mockMvc.perform(get("/api/v1/forms/" + formId + "/offline-package").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.publishedVersion.versionNumber").value(1));

  // GET /submissions (liste + detail), PATCH /draft, request-correction, corrections, reject.
  String subId = createSubmission(tokenA, formId, versionId, UUID.randomUUID());
  mockMvc.perform(get("/api/v1/submissions").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].id").value(subId));
  mockMvc.perform(get("/api/v1/submissions/" + subId).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(subId));
  mockMvc.perform(patch("/api/v1/submissions/" + subId + "/draft").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"payloadJson\":\"{}\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.latestVersionNumber").value(2));
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/submit").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SOUMISE"));
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/request-correction").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{}"))
    .andExpect(status().isBadRequest());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/request-correction").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Donnee incomplete\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("A_CORRIGER"));
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/corrections").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"payloadJson\":\"{}\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DRAFT"));
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/submit").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SOUMISE"));
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/reject").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{}"))
    .andExpect(status().isBadRequest());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/reject").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Valeur hors bornes\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("REJETEE"));

  // GET /sync/status (jamais teste).
  UUID deviceId = UUID.randomUUID();
  UUID syncClient = UUID.randomUUID();
  String syncResp = syncBatch(tokenA, deviceId, formId, versionId, project, syncClient);
  assertEquals("ACCEPTED", JsonPath.parse(syncResp).read("$.data[0].status", String.class));
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", deviceId.toString())
    .header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.data[0].status").value("ACCEPTED"))
    .andExpect(jsonPath("$.data[0].clientUuid").value(syncClient.toString()));

  // Upload-init, chunks, complete (jamais testes).
  String init = mockMvc.perform(post("/api/v1/attachments/upload-init").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"filename\":\"r.txt\",\"contentType\":\"text/plain\"}"))
    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  String attachmentId = JsonPath.parse(init).read("$.data.attachmentId", String.class);
  mockMvc.perform(put("/api/v1/attachments/" + attachmentId + "/chunks/0").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_OCTET_STREAM).content("contenu".getBytes(StandardCharsets.UTF_8)))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("UPLOADING"));
  mockMvc.perform(post("/api/v1/attachments/" + attachmentId + "/complete").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("UPLOADED"))
    .andExpect(jsonPath("$.data.sizeBytes").value(7));
 }

 @Test
 void collectionEndpointsRejectUserWithoutPermission() throws Exception {
  String formId = createForm(tokenA, "F-403", project);
  String versionId = publishForm(tokenA, formId);
  String subId = createSubmission(tokenA, formId, versionId, UUID.randomUUID());
  // Meme organisation que le projet, aucun role : isole le refus de droit (403) du perimetre (404).
  String noRoleToken = login(support.newUserInOrganization(project.getOrganization(), null).getEmail());
  String unknownId = UUID.randomUUID().toString();

  // Formulaires (15 operations).
  mockMvc.perform(get("/api/v1/forms").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
  mockMvc.perform(post("/api/v1/forms").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON)
    .content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"F-X\",\"title\":\"X\"}")).andExpect(status().isForbidden());
  mockMvc.perform(get("/api/v1/forms/" + formId).header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(patch("/api/v1/forms/" + formId).header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"X\"}")).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/questions").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON)
    .content("{\"questionId\":\"qx\",\"type\":\"TEXTE\",\"label\":\"X\"}")).andExpect(status().isForbidden());
  mockMvc.perform(patch("/api/v1/forms/" + formId + "/questions/q1").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON)
    .content("{\"questionId\":\"q1\",\"type\":\"TEXTE\",\"label\":\"X\"}")).andExpect(status().isForbidden());
  mockMvc.perform(delete("/api/v1/forms/" + formId + "/questions/q1").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/validate").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/publish").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(get("/api/v1/forms/" + formId + "/versions").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(get("/api/v1/forms/" + formId + "/offline-package").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/archive").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}")).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/expire").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON)
    .content("{\"expiresAt\":\"2030-01-01T00:00:00Z\",\"reason\":\"x\"}")).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/reactivate").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}")).andExpect(status().isForbidden());
  mockMvc.perform(get("/api/v1/forms/" + formId + "/status").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());

  // Soumissions (11 operations).
  mockMvc.perform(get("/api/v1/submissions").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/submissions").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON)
    .content("{\"formId\":\"" + formId + "\",\"clientUuid\":\"" + UUID.randomUUID() + "\",\"formVersionId\":\"" + versionId + "\"}")).andExpect(status().isForbidden());
  mockMvc.perform(get("/api/v1/submissions/" + subId).header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(patch("/api/v1/submissions/" + subId + "/draft").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/submit").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/validate-supervisor").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/validate").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/reject").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}")).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/request-correction").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}")).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/corrections").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
  mockMvc.perform(get("/api/v1/submissions/" + subId + "/history").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());

  // Synchronisation (2), pieces jointes (3), imports (1).
  mockMvc.perform(post("/api/v1/sync/batch").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON)
    .content("{\"deviceId\":\"" + UUID.randomUUID() + "\",\"items\":[{\"clientUuid\":\"" + UUID.randomUUID() + "\",\"formId\":\"" + formId
      + "\",\"formVersionId\":\"" + versionId + "\",\"projectId\":\"" + project.getId() + "\"}]}")).andExpect(status().isForbidden());
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", unknownId).header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/attachments/upload-init").header("Authorization", "Bearer " + noRoleToken).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
  mockMvc.perform(put("/api/v1/attachments/" + unknownId + "/chunks/0").header("Authorization", "Bearer " + noRoleToken)
    .contentType(MediaType.APPLICATION_OCTET_STREAM).content("x".getBytes(StandardCharsets.UTF_8))).andExpect(status().isForbidden());
  mockMvc.perform(post("/api/v1/attachments/" + unknownId + "/complete").header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
  mockMvc.perform(multipart("/api/v1/imports/collections")
      .file(new MockMultipartFile("file", "collectes.csv", "text/csv", "clientUuid,payloadJson\n".getBytes(StandardCharsets.UTF_8)))
      .param("formId", formId).header("Authorization", "Bearer " + noRoleToken))
    .andExpect(status().isForbidden());

  // 401 sans jeton (socle).
  mockMvc.perform(get("/api/v1/forms")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
 }

 @Test
 void collectionOnForeignOrganizationReturnsNotFound() throws Exception {
  String formId = createForm(tokenA, "F-404", project);
  String versionId = publishForm(tokenA, formId);
  String subId = createSubmission(tokenA, formId, versionId, UUID.randomUUID());
  UUID deviceId = UUID.randomUUID();
  assertEquals("ACCEPTED", JsonPath.parse(syncBatch(tokenA, deviceId, formId, versionId, project, UUID.randomUUID())).read("$.data[0].status", String.class));
  String init = mockMvc.perform(post("/api/v1/attachments/upload-init").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"filename\":\"r.txt\"}"))
    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  String attachmentId = JsonPath.parse(init).read("$.data.attachmentId", String.class);

  // Perimetre organisation : un admin d une autre organisation obtient 404 identique a un inconnu.
  String foreignAdmin = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());

  // Formulaires.
  mockMvc.perform(get("/api/v1/forms").param("projectId", project.getId().toString()).header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
  mockMvc.perform(get("/api/v1/forms").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty());
  mockMvc.perform(post("/api/v1/forms").header("Authorization", "Bearer " + foreignAdmin).contentType(MediaType.APPLICATION_JSON)
    .content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"F-F\",\"title\":\"X\"}")).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/forms/" + formId).header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(patch("/api/v1/forms/" + formId).header("Authorization", "Bearer " + foreignAdmin).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"X\"}")).andExpect(status().isNotFound());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/questions").header("Authorization", "Bearer " + foreignAdmin).contentType(MediaType.APPLICATION_JSON)
    .content("{\"questionId\":\"q\",\"type\":\"TEXTE\",\"label\":\"X\"}")).andExpect(status().isNotFound());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/validate").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/publish").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/forms/" + formId + "/versions").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/forms/" + formId + "/offline-package").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(post("/api/v1/forms/" + formId + "/archive").header("Authorization", "Bearer " + foreignAdmin).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}")).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/forms/" + formId + "/status").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());

  // Soumissions, y compris le nouveau filtre formId hors perimetre.
  mockMvc.perform(get("/api/v1/submissions").param("projectId", project.getId().toString()).header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/submissions").param("formId", formId).header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
  mockMvc.perform(get("/api/v1/submissions").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty());
  mockMvc.perform(post("/api/v1/submissions").header("Authorization", "Bearer " + foreignAdmin).contentType(MediaType.APPLICATION_JSON)
    .content("{\"formId\":\"" + formId + "\",\"clientUuid\":\"" + UUID.randomUUID() + "\",\"formVersionId\":\"" + versionId + "\"}")).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/submissions/" + subId).header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/submit").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/validate-supervisor").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/validate").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/reject").header("Authorization", "Bearer " + foreignAdmin).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}")).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/submissions/" + subId + "/history").header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());

  // Sync : revendication du projet d autrui -> REJECTED sans serverId, et aucun receipt n est ecrit (pas d empoisonnement).
  UUID attackDevice = UUID.randomUUID();
  String attackResp = syncBatch(foreignAdmin, attackDevice, formId, versionId, project, UUID.randomUUID());
  assertEquals("REJECTED", JsonPath.parse(attackResp).read("$.data[0].status", String.class));
  assertFalse(attackResp.contains(subId));
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", deviceId.toString()).header("Authorization", "Bearer " + foreignAdmin))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", attackDevice.toString()).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());

  // Pieces jointes : le televersement est limite au proprietaire (createdBy), meme pour un admin d une autre organisation.
  mockMvc.perform(put("/api/v1/attachments/" + attachmentId + "/chunks/0").header("Authorization", "Bearer " + foreignAdmin)
    .contentType(MediaType.APPLICATION_OCTET_STREAM).content("x".getBytes(StandardCharsets.UTF_8))).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
  mockMvc.perform(post("/api/v1/attachments/" + attachmentId + "/complete").header("Authorization", "Bearer " + foreignAdmin)
    .contentType(MediaType.APPLICATION_JSON).content("{\"sha256\":\"x\"}")).andExpect(status().isNotFound());
 }

 @Test
 void projectScopedAssignmentIsolatesCollectionPerimeter() throws Exception {
  // Affectation limitee a un autre projet de la meme organisation : listes filtrees, 404 sur les accès directs (M4-A1).
  ProjectRef assigned = projectRepository.save(new ProjectRef(project.getOrganization(),
    "P-" + UUID.randomUUID().toString().substring(0, 6), "Projet affecte M4"));
  String outsideForm = createForm(tokenA, "F-SCP-OUT", project);
  String outsideVer = publishForm(tokenA, outsideForm);
  String outsideSub = createSubmission(tokenA, outsideForm, outsideVer, UUID.randomUUID());
  String insideForm = createForm(tokenA, "F-SCP-IN", assigned);
  String insideVer = publishForm(tokenA, insideForm);
  String insideSub = createSubmission(tokenA, insideForm, insideVer, UUID.randomUUID());

  var scopedUser = support.newUserInOrganization(project.getOrganization(), null);
  assignmentRepository.save(new UserRoleAssignment(scopedUser, roleRepository.findByCode("SE").orElseThrow(),
    project.getOrganization(), assigned, null, null, null, null, null));
  String scopedToken = login(scopedUser.getEmail());

  mockMvc.perform(get("/api/v1/forms").header("Authorization", "Bearer " + scopedToken))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.data.content.length()").value(1))
    .andExpect(jsonPath("$.data.content[0].id").value(insideForm));
  mockMvc.perform(get("/api/v1/submissions").header("Authorization", "Bearer " + scopedToken))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.data.content.length()").value(1))
    .andExpect(jsonPath("$.data.content[0].id").value(insideSub));

  // Acces directs hors perimetre : 404 identique a un inconnu.
  mockMvc.perform(get("/api/v1/forms/" + outsideForm).header("Authorization", "Bearer " + scopedToken)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
  mockMvc.perform(get("/api/v1/forms").param("projectId", project.getId().toString()).header("Authorization", "Bearer " + scopedToken)).andExpect(status().isNotFound());
  mockMvc.perform(post("/api/v1/forms").header("Authorization", "Bearer " + scopedToken).contentType(MediaType.APPLICATION_JSON)
    .content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"F-NE\",\"title\":\"Hors perimetre\"}")).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/submissions/" + outsideSub).header("Authorization", "Bearer " + scopedToken)).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/submissions").param("projectId", project.getId().toString()).header("Authorization", "Bearer " + scopedToken)).andExpect(status().isNotFound());
  mockMvc.perform(get("/api/v1/submissions").param("formId", outsideForm).header("Authorization", "Bearer " + scopedToken)).andExpect(status().isNotFound());

  // Le projet d affectation reste accessible.
  mockMvc.perform(get("/api/v1/forms/" + insideForm).header("Authorization", "Bearer " + scopedToken)).andExpect(status().isOk());
  mockMvc.perform(get("/api/v1/submissions/" + insideSub).header("Authorization", "Bearer " + scopedToken)).andExpect(status().isOk());
 }

 @Test
 void submissionCreateHidesForeignClientUuid() throws Exception {
  // Organisation B : formulaire + soumission portant le clientUuid partage.
  Organization orgB = support.newOrganization();
  ProjectRef projectB = projectRepository.save(new ProjectRef(orgB, "P-" + UUID.randomUUID().toString().substring(0, 6), "Projet B M4"));
  String foreignToken = login(support.newOperationalUserInOrganization(orgB).getEmail());
  String formB = createForm(foreignToken, "F-OB", projectB);
  String verB = publishForm(foreignToken, formB);
  UUID shared = UUID.randomUUID();
  createSubmission(foreignToken, formB, verB, shared);

  // Organisation A, meme clientUuid sur son propre formulaire : 404 masque (jamais un 409 revelant l existence du doublon etranger).
  String formA = createForm(tokenA, "F-OA", project);
  String verA = publishForm(tokenA, formA);
  mockMvc.perform(post("/api/v1/submissions").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"formId\":\"" + formA + "\",\"clientUuid\":\"" + shared + "\",\"formVersionId\":\"" + verA + "\",\"payloadJson\":\"{}\"}"))
    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));

  // Double sur un meme projet : 409 explicite (doublon legitime).
  UUID own = UUID.randomUUID();
  createSubmission(tokenA, formA, verA, own);
  mockMvc.perform(post("/api/v1/submissions").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"formId\":\"" + formA + "\",\"clientUuid\":\"" + own + "\",\"formVersionId\":\"" + verA + "\",\"payloadJson\":\"{}\"}"))
    .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONFLICT"));
 }

 @Test
 void finalValidatorMustDifferFromCreator() throws Exception {
  String formId = createForm(tokenA, "F-SEP", project);
  String versionId = publishForm(tokenA, formId);
  String subId = createSubmission(tokenA, formId, versionId, UUID.randomUUID());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/submit").header("Authorization", "Bearer " + tokenA)).andExpect(status().isOk());
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/validate-supervisor").header("Authorization", "Bearer " + tokenA)).andExpect(status().isOk());

  // Separation createur/validateur final : 403 pour le createur (SubmissionService.validateFinal).
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/validate").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
  // Un autre validateur de la meme organisation peut valider.
  mockMvc.perform(post("/api/v1/submissions/" + subId + "/validate").header("Authorization", "Bearer " + tokenB))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VALIDEE"));
 }

 @Test
 void syncStatusIsScopedToDeviceOwnerAndPerimeter() throws Exception {
  ProjectRef otherProject = projectRepository.save(new ProjectRef(project.getOrganization(),
    "P-" + UUID.randomUUID().toString().substring(0, 6), "Projet sync M4"));
  String formMain = createForm(tokenA, "F-SYN-A", project);
  String verMain = publishForm(tokenA, formMain);
  String formOther = createForm(tokenA, "F-SYN-B", otherProject);
  String verOther = publishForm(tokenA, formOther);

  UUID deviceMain = UUID.randomUUID();
  UUID deviceOther = UUID.randomUUID();
  assertEquals("ACCEPTED", JsonPath.parse(syncBatch(tokenA, deviceMain, formMain, verMain, project, UUID.randomUUID())).read("$.data[0].status", String.class));
  assertEquals("ACCEPTED", JsonPath.parse(syncBatch(tokenA, deviceOther, formOther, verOther, otherProject, UUID.randomUUID())).read("$.data[0].status", String.class));

  // Proprietaire des appareils : retrouve ses receipts sur ses deux appareils.
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", deviceMain.toString()).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", deviceOther.toString()).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

  // Agent affecte uniquement a otherProject : appareils d autrui invisibles (propriete), son propre appareil filtre par perimetre.
  var scopedAgent = support.newUserInOrganization(project.getOrganization(), null);
  assignmentRepository.save(new UserRoleAssignment(scopedAgent, roleRepository.findByCode("AGENT").orElseThrow(),
    project.getOrganization(), otherProject, null, null, null, null, null));
  String agentToken = login(scopedAgent.getEmail());
  UUID agentDevice = UUID.randomUUID();
  assertEquals("ACCEPTED", JsonPath.parse(syncBatch(agentToken, agentDevice, formOther, verOther, otherProject, UUID.randomUUID())).read("$.data[0].status", String.class));
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", deviceMain.toString()).header("Authorization", "Bearer " + agentToken))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", deviceOther.toString()).header("Authorization", "Bearer " + agentToken))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", agentDevice.toString()).header("Authorization", "Bearer " + agentToken))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1))
    .andExpect(jsonPath("$.data[0].status").value("ACCEPTED"));

  // L agent ne peut pas consulter les receipts d un appareil qu il ne possede pas, meme dans son perimetre.
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", agentDevice.toString()).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());

  // Admin d une autre organisation : liste vide, identique a un device inconnu (anti-oracle).
  String foreignAdmin = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", deviceMain.toString()).header("Authorization", "Bearer " + foreignAdmin))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", agentDevice.toString()).header("Authorization", "Bearer " + foreignAdmin))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
 }

 @Test
 void syncBatchNeverLeaksForeignServerId() throws Exception {
  // Organisation B a deja synchronise ce clientUuid.
  Organization orgB = support.newOrganization();
  ProjectRef projectB = projectRepository.save(new ProjectRef(orgB, "P-" + UUID.randomUUID().toString().substring(0, 6), "Projet B M4"));
  String foreignToken = login(support.newOperationalUserInOrganization(orgB).getEmail());
  String formB = createForm(foreignToken, "F-SB", projectB);
  String verB = publishForm(foreignToken, formB);
  UUID clientU = UUID.randomUUID();
  String batchB = syncBatch(foreignToken, UUID.randomUUID(), formB, verB, projectB, clientU);
  assertEquals("ACCEPTED", JsonPath.parse(batchB).read("$.data[0].status", String.class));
  String foreignSubId = JsonPath.parse(batchB).read("$.data[0].serverId", String.class);

  // Rejeu du meme clientUuid depuis l organisation A : CONFLICT, jamais le serverId de B.
  String formA = createForm(tokenA, "F-SA", project);
  String verA = publishForm(tokenA, formA);
  String conflictResp = syncBatch(tokenA, UUID.randomUUID(), formA, verA, project, clientU);
  assertEquals("CONFLICT", JsonPath.parse(conflictResp).read("$.data[0].status", String.class));
  assertFalse(conflictResp.contains(foreignSubId));

  // Revendication directe du projet B : REJECTED hors perimetre, aucun serverId.
  String claimResp = syncBatch(tokenA, UUID.randomUUID(), formB, verB, projectB, UUID.randomUUID());
  assertEquals("REJECTED", JsonPath.parse(claimResp).read("$.data[0].status", String.class));
  assertFalse(claimResp.contains(foreignSubId));
 }

 @Test
 void attachmentChunkAndCompleteRequireOwnership() throws Exception {
  String init = mockMvc.perform(post("/api/v1/attachments/upload-init").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"filename\":\"r.txt\",\"contentType\":\"text/plain\"}"))
    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  String attachmentId = JsonPath.parse(init).read("$.data.attachmentId", String.class);

  // Un autre utilisateur de la meme organisation (ADMIN, droit attachment:upload) ne peut pas toucher a la piece jointe d autrui : 404 masque (anti-IDOR).
  mockMvc.perform(put("/api/v1/attachments/" + attachmentId + "/chunks/0").header("Authorization", "Bearer " + tokenB)
    .contentType(MediaType.APPLICATION_OCTET_STREAM).content("x".getBytes(StandardCharsets.UTF_8)))
    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
  mockMvc.perform(post("/api/v1/attachments/" + attachmentId + "/complete").header("Authorization", "Bearer " + tokenB)
    .contentType(MediaType.APPLICATION_JSON).content("{\"sha256\":\"x\"}"))
    .andExpect(status().isNotFound());

  // Le proprietaire conserve l acces.
  mockMvc.perform(put("/api/v1/attachments/" + attachmentId + "/chunks/0").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_OCTET_STREAM).content("hello".getBytes(StandardCharsets.UTF_8)))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("UPLOADING"));
  mockMvc.perform(post("/api/v1/attachments/" + attachmentId + "/complete").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("UPLOADED"))
    .andExpect(jsonPath("$.data.sizeBytes").value(5));
 }

 @Test
 void attachmentRejectsInvalidTypeOversizeAndCorruption() throws Exception {
  // Extension non autorisee.
  mockMvc.perform(post("/api/v1/attachments/upload-init").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"filename\":\"virus.exe\"}"))
    .andExpect(status().isBadRequest());
  // Taille declaree au-dela de la limite (20 Mo).
  mockMvc.perform(post("/api/v1/attachments/upload-init").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"filename\":\"r.txt\",\"sizeBytes\":999999999}"))
    .andExpect(status().isBadRequest());
  // Fichier corrompu : empreinte declaree incoherente -> 409, contenu assemble supprime.
  String init = mockMvc.perform(post("/api/v1/attachments/upload-init").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON).content("{\"filename\":\"r.txt\",\"contentType\":\"text/plain\"}"))
    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  String attachmentId = JsonPath.parse(init).read("$.data.attachmentId", String.class);
  mockMvc.perform(put("/api/v1/attachments/" + attachmentId + "/chunks/0").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_OCTET_STREAM).content("abc".getBytes(StandardCharsets.UTF_8)))
    .andExpect(status().isOk());
  mockMvc.perform(post("/api/v1/attachments/" + attachmentId + "/complete").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"sha256\":\"0000000000000000000000000000000000000000000000000000000000000000\"}"))
    .andExpect(status().isConflict());
 }

 @Test
 void attachmentMultipartUploadAndSecureDownload() throws Exception {
  String formId = createForm(tokenA, "F-ATT", project);
  String versionId = publishForm(tokenA, formId);
  String subId = createSubmission(tokenA, formId, versionId, UUID.randomUUID());
  byte[] content = "justificatif terrain".getBytes(StandardCharsets.UTF_8);
  MockMultipartFile file = new MockMultipartFile("file", "justif.txt", "text/plain", content);
  String body = mockMvc.perform(multipart("/api/v1/attachments/upload").file(file)
      .param("submissionId", subId).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isCreated())
    .andExpect(jsonPath("$.data.status").value("UPLOADED"))
    .andExpect(jsonPath("$.data.submissionId").value(subId))
    .andReturn().getResponse().getContentAsString();
  String attachmentId = JsonPath.parse(body).read("$.data.id", String.class);

  byte[] downloaded = mockMvc.perform(get("/api/v1/attachments/" + attachmentId + "/download")
      .header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
  assertArrayEquals(content, downloaded);

  mockMvc.perform(get("/api/v1/submissions/" + subId + "/attachments").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value(attachmentId));

  // Un utilisateur d une autre organisation ne telecharge pas (404 masque).
  String foreignAdmin = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());
  mockMvc.perform(get("/api/v1/attachments/" + attachmentId + "/download").header("Authorization", "Bearer " + foreignAdmin))
    .andExpect(status().isNotFound());
 }

 @Test
 void submissionRejectsIncompatibleFormVersion() throws Exception {
  String formA = createForm(tokenA, "F-VER-A", project);
  String verA = publishForm(tokenA, formA);
  String formB = createForm(tokenA, "F-VER-B", project);
  String verB = publishForm(tokenA, formB);
  mockMvc.perform(post("/api/v1/submissions").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"formId\":\"" + formA + "\",\"clientUuid\":\"" + UUID.randomUUID() + "\",\"formVersionId\":\"" + verB + "\"}"))
    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  // Version valide : creation acceptee.
  createSubmission(tokenA, formA, verA, UUID.randomUUID());
 }

 @Test
 void syncDeviceBelongsToSingleUserAndRejectedItemsCanBeReplayed() throws Exception {
  String formId = createForm(tokenA, "F-SYN-OWN", project);
  String versionId = publishForm(tokenA, formId);
  UUID deviceA = UUID.randomUUID();
  assertEquals("ACCEPTED", JsonPath.parse(syncBatch(tokenA, deviceA, formId, versionId, project, UUID.randomUUID())).read("$.data[0].status", String.class));

  // Un autre utilisateur reutilisant l appareil de A est rejete globalement (aucun receipt).
  String foreign = syncBatch(tokenB, deviceA, formId, versionId, project, UUID.randomUUID());
  assertEquals("REJECTED", JsonPath.parse(foreign).read("$.data[0].status", String.class));
  mockMvc.perform(get("/api/v1/sync/status").param("deviceId", deviceA.toString()).header("Authorization", "Bearer " + tokenB))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());

  // Formulaire avec question obligatoire : un rejet n est pas terminal, le meme clientUuid peut etre rejoue apres correction.
  String formReq = createForm(tokenA, "F-SYN-REQ", project);
  mockMvc.perform(post("/api/v1/forms/" + formReq + "/questions").header("Authorization", "Bearer " + tokenA)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"questionId\":\"q1\",\"type\":\"TEXT\",\"label\":\"Nom\",\"required\":true}"))
    .andExpect(status().isOk());
  mockMvc.perform(post("/api/v1/forms/" + formReq + "/validate").header("Authorization", "Bearer " + tokenA)).andExpect(status().isOk());
  String published = mockMvc.perform(post("/api/v1/forms/" + formReq + "/publish").header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  String reqVersion = JsonPath.parse(published).read("$.data.id", String.class);

  UUID deviceB = UUID.randomUUID();
  UUID client = UUID.randomUUID();
  String rejected = syncBatchWithPayload(tokenA, deviceB, formReq, reqVersion, project, client, "{}");
  assertEquals("REJECTED", JsonPath.parse(rejected).read("$.data[0].status", String.class));

  String validPayload = "{\"answers\":[{\"questionId\":\"q1\",\"value\":\"ok\"}]}";
  String accepted = syncBatchWithPayload(tokenA, deviceB, formReq, reqVersion, project, client, validPayload);
  assertEquals("ACCEPTED", JsonPath.parse(accepted).read("$.data[0].status", String.class));

  String duplicate = syncBatchWithPayload(tokenA, deviceB, formReq, reqVersion, project, client, validPayload);
  assertEquals("DUPLICATE", JsonPath.parse(duplicate).read("$.data[0].status", String.class));
 }

 @Test
 @Transactional(propagation = Propagation.NOT_SUPPORTED)
 void importCollectionsCsvAndExcelAreRealAndIdempotent() throws Exception {
  String formId = createForm(tokenA, "F-IMP", project);
  publishForm(tokenA, formId);

  UUID c1 = UUID.randomUUID();
  String csv = "clientUuid,payloadJson\n" + c1 + ",{}\n";
  byte[] csvBytes = csv.getBytes(StandardCharsets.UTF_8);
  String first = mockMvc.perform(multipart("/api/v1/imports/collections")
      .file(new MockMultipartFile("file", "collectes.csv", "text/csv", csvBytes))
      .param("formId", formId).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.data.importedRows").value(1))
    .andExpect(jsonPath("$.data.status").value("COMPLETED"))
    .andExpect(jsonPath("$.data.duplicateFile").value(false))
    .andReturn().getResponse().getContentAsString();
  String jobId = JsonPath.parse(first).read("$.data.id", String.class);
  mockMvc.perform(get("/api/v1/imports/collections/" + jobId).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.importedRows").value(1));

  // Idempotence : meme fichier, pas de nouvelle collecte.
  mockMvc.perform(multipart("/api/v1/imports/collections")
      .file(new MockMultipartFile("file", "collectes.csv", "text/csv", csvBytes))
      .param("formId", formId).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.duplicateFile").value(true));

  // Excel reel (xlsx genere par POI).
  UUID c2 = UUID.randomUUID();
  byte[] xlsx = xlsx("clientUuid", "payloadJson", c2.toString(), "{}");
  mockMvc.perform(multipart("/api/v1/imports/collections")
      .file(new MockMultipartFile("file", "collectes.xlsx",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", xlsx))
      .param("formId", formId).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isOk()).andExpect(jsonPath("$.data.importedRows").value(1));
 }

 @Test
 @Transactional(propagation = Propagation.NOT_SUPPORTED)
 void importRejectsWrongFormatAndCorruptedFile() throws Exception {
  String formId = createForm(tokenA, "F-IMP-ERR", project);
  publishForm(tokenA, formId);
  // Mauvais format.
  mockMvc.perform(multipart("/api/v1/imports/collections")
      .file(new MockMultipartFile("file", "collectes.txt", "text/plain", "x".getBytes(StandardCharsets.UTF_8)))
      .param("formId", formId).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isBadRequest());
  // Fichier corrompu (xlsx illisible).
  mockMvc.perform(multipart("/api/v1/imports/collections")
      .file(new MockMultipartFile("file", "corrompu.xlsx",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "pas un zip".getBytes(StandardCharsets.UTF_8)))
      .param("formId", formId).header("Authorization", "Bearer " + tokenA))
    .andExpect(status().isBadRequest());
 }

 private String createForm(String token, String code, ProjectRef target) throws Exception {
  String body = mockMvc.perform(post("/api/v1/forms").header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"projectId\":\"" + target.getId() + "\",\"code\":\"" + code + "\",\"title\":\"Formulaire " + code + "\"}"))
    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  return JsonPath.parse(body).read("$.data.id", String.class);
 }

 private void addQuestion(String token, String formId, String questionId) throws Exception {
  mockMvc.perform(post("/api/v1/forms/" + formId + "/questions").header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"questionId\":\"" + questionId + "\",\"type\":\"TEXTE\",\"label\":\"Question " + questionId + "\",\"required\":false}"))
    .andExpect(status().isOk());
 }

 private String publishForm(String token, String formId) throws Exception {
  // Validation/publication exigent au moins une question (BF-M4-01) : on complete le brouillon si besoin.
  addQuestion(token, formId, "qpub-" + UUID.randomUUID().toString().substring(0, 8));
  mockMvc.perform(post("/api/v1/forms/" + formId + "/validate").header("Authorization", "Bearer " + token))
    .andExpect(status().isOk());
  String published = mockMvc.perform(post("/api/v1/forms/" + formId + "/publish").header("Authorization", "Bearer " + token))
    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  return JsonPath.parse(published).read("$.data.id", String.class);
 }

 private String createSubmission(String token, String formId, String formVersionId, UUID clientUuid) throws Exception {
  String body = mockMvc.perform(post("/api/v1/submissions").header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"formId\":\"" + formId + "\",\"clientUuid\":\"" + clientUuid + "\",\"formVersionId\":\"" + formVersionId + "\",\"payloadJson\":\"{}\"}"))
    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  return JsonPath.parse(body).read("$.data.id", String.class);
 }

 private String syncBatch(String token, UUID deviceId, String formId, String formVersionId, ProjectRef target, UUID clientUuid) throws Exception {
  return syncBatchWithPayload(token, deviceId, formId, formVersionId, target, clientUuid, "{}");
 }

 private String syncBatchWithPayload(String token, UUID deviceId, String formId, String formVersionId, ProjectRef target,
   UUID clientUuid, String payloadJson) throws Exception {
  String escaped = payloadJson.replace("\\", "\\\\").replace("\"", "\\\"");
  String body = "{\"deviceId\":\"" + deviceId + "\",\"items\":[{\"clientUuid\":\"" + clientUuid + "\",\"formId\":\"" + formId
    + "\",\"formVersionId\":\"" + formVersionId + "\",\"projectId\":\"" + target.getId() + "\",\"payloadJson\":\"" + escaped + "\"}]}";
  return mockMvc.perform(post("/api/v1/sync/batch").header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON).content(body))
    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
 }

 private byte[] xlsx(String h1, String h2, String v1, String v2) throws Exception {
  try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
   var sheet = workbook.createSheet("collectes");
   var header = sheet.createRow(0);
   header.createCell(0).setCellValue(h1);
   header.createCell(1).setCellValue(h2);
   var row = sheet.createRow(1);
   row.createCell(0).setCellValue(v1);
   row.createCell(1).setCellValue(v2);
   workbook.write(out);
   return out.toByteArray();
  }
 }

}
