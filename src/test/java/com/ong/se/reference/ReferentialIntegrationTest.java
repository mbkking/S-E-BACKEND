// Classe Java ReferentialIntegrationTest du backend S&E.
package com.ong.se.reference;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.AuthTestSupport;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;
import com.ong.se.reference.infrastructure.persistence.CommuneRepository;
import com.ong.se.reference.infrastructure.persistence.DepartmentRepository;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReferentialIntegrationTest extends PostgresIntegrationTest {

	private static final String REGIONS = "/api/v1/referentials/regions";
	private static final String DEPARTMENTS = "/api/v1/referentials/departments";
	private static final String COMMUNES = "/api/v1/referentials/communes";
	private static final String VILLAGES = "/api/v1/referentials/villages";

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private RegionRepository regionRepository;
	@Autowired
	private DepartmentRepository departmentRepository;
	@Autowired
	private CommuneRepository communeRepository;
	@Autowired
	private VillageRepository villageRepository;
	@Autowired
	private UserRepository userRepository;
	@Autowired
	private OrganizationRepository organizationRepository;
	@Autowired
	private RoleRepository roleRepository;
	@Autowired
	private UserRoleAssignmentRepository assignmentRepository;
	@Autowired
	private PasswordEncoder passwordEncoder;

	private AuthTestSupport support;
	private Region region;
	private Department department;
	private Commune commune;
	private Village village;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
		region = regionRepository.save(new Region("BF-01", "Boucle du Mouhoun"));
		department = departmentRepository.save(new Department(region, "BF-01-01", "Balé"));
		commune = communeRepository.save(new Commune(department, "BF-01-01-01", "Boromo"));
		village = villageRepository.save(new Village(commune, "BF-01-01-01-01", "Boromo-Ville"));
	}

	@Test
	void listRegionsRequiresAuthentication() throws Exception {
		mockMvc.perform(get(REGIONS)).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void listRegionsRequiresReferenceReadPermission() throws Exception {
		String noRoleToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
		mockMvc.perform(get(REGIONS).header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	@Test
	void listAndGetRegions() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		mockMvc.perform(get(REGIONS).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].code").value("BF-01"))
				.andExpect(jsonPath("$.data.content[0].name").value("Boucle du Mouhoun"))
				.andExpect(jsonPath("$.data.content[0].active").value(true));
		mockMvc.perform(get(REGIONS + "/" + region.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value(region.getId().toString()));
		mockMvc.perform(get(REGIONS + "/" + UUID.randomUUID()).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void listDepartmentsFiltersByRegion() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		mockMvc.perform(get(DEPARTMENTS).param("regionId", region.getId().toString())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].regionId").value(region.getId().toString()))
				.andExpect(jsonPath("$.data.content[0].code").value("BF-01-01"));
		mockMvc.perform(get(DEPARTMENTS + "/" + department.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.code").value("BF-01-01"));
	}

	@Test
	void listCommunesAndVillages() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		mockMvc.perform(get(COMMUNES).param("departmentId", department.getId().toString())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].departmentId").value(department.getId().toString()));
		mockMvc.perform(get(COMMUNES + "/" + commune.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(get(VILLAGES).param("communeId", commune.getId().toString())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].communeId").value(commune.getId().toString()));
		mockMvc.perform(get(VILLAGES + "/" + village.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.code").value("BF-01-01-01-01"));
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return com.jayway.jsonpath.JsonPath.parse(body).read("$.data.accessToken", String.class);
	}

	@Test
	void adminCanCreateAndUpdateRegion() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());
		String created = mockMvc.perform(post(REGIONS).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"BF-02\",\"name\":\"Cascades\",\"active\":true}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.code").value("BF-02")).andReturn().getResponse().getContentAsString();
		String id = JsonPath.parse(created).read("$.data.id", String.class);
		mockMvc.perform(patch(REGIONS + "/" + id).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Cascades Updated\",\"active\":false}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value("Cascades Updated")).andExpect(jsonPath("$.data.active").value(false));
	}
}
