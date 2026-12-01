// Classe Java IdentityModelIntegrationTest du backend S&E.
package com.ong.se.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.identity.domain.AuthSession;
import com.ong.se.identity.domain.LoginAttempt;
import com.ong.se.identity.domain.PasswordResetToken;
import com.ong.se.identity.domain.RefreshToken;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.AuthSessionRepository;
import com.ong.se.identity.infrastructure.persistence.LoginAttemptRepository;
import com.ong.se.identity.infrastructure.persistence.PasswordResetTokenRepository;
import com.ong.se.identity.infrastructure.persistence.RefreshTokenRepository;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;
import com.ong.se.reference.infrastructure.persistence.CommuneRepository;
import com.ong.se.reference.infrastructure.persistence.DepartmentRepository;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;
import com.ong.se.support.PostgresIntegrationTest;

@Transactional
class IdentityModelIntegrationTest extends PostgresIntegrationTest {

	@Autowired
	private OrganizationRepository organizationRepository;

	@Autowired
	private RegionRepository regionRepository;

	@Autowired
	private DepartmentRepository departmentRepository;

	@Autowired
	private CommuneRepository communeRepository;

	@Autowired
	private VillageRepository villageRepository;

	@Autowired
	private ProjectRefRepository projectRefRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRoleAssignmentRepository assignmentRepository;

	@Autowired
	private AuthSessionRepository sessionRepository;

	@Autowired
	private RefreshTokenRepository refreshTokenRepository;

	@Autowired
	private PasswordResetTokenRepository passwordResetTokenRepository;

	@Autowired
	private LoginAttemptRepository loginAttemptRepository;

	@Autowired
	private AuditEventRepository auditEventRepository;

	@Test
	void mapsTheSeededRolePermissionMatrix() {
		Role admin = roleRepository.findByCode("ADMIN").orElseThrow();
		Role direction = roleRepository.findByCode("DIR").orElseThrow();
		Role bailleur = roleRepository.findByCode("BAIL").orElseThrow();

		assertEquals(23, admin.getPermissions().size());
		assertEquals(6, direction.getPermissions().size());
		assertEquals(5, bailleur.getPermissions().size());
		assertFalse(direction.getPermissions().stream().anyMatch(permission -> "audit:read".equals(permission.getCode())));
		assertFalse(bailleur.getPermissions().stream()
				.anyMatch(permission -> "project:read_metadata".equals(permission.getCode())));
	}

	@Test
	void persistsTheFullScopeChainAndSessionArtifacts() {
		String suffix = UUID.randomUUID().toString();
		Organization organization = organizationRepository.save(new Organization("ORG-" + suffix, "Organisation " + suffix));
		Region region = regionRepository.save(new Region("REG-" + suffix, "Region " + suffix));
		Department department = departmentRepository.save(new Department(region, "DEP-" + suffix, "Departement " + suffix));
		Commune commune = communeRepository.save(new Commune(department, "COM-" + suffix, "Commune " + suffix));
		Village village = villageRepository.save(new Village(commune, "VIL-" + suffix, "Village " + suffix));
		ProjectRef project = projectRefRepository.save(new ProjectRef(organization, "PRJ-" + suffix, "Projet " + suffix));

		User user = userRepository.save(new User(organization, "model-" + suffix + "@example.org",
				"Modele", "Test", "$argon2id$placeholder"));
		Role admin = roleRepository.findByCode("ADMIN").orElseThrow();
		UserRoleAssignment assignment = assignmentRepository.save(new UserRoleAssignment(
				user, admin, organization, project, null, null, null, village, null));

		AuthSession session = sessionRepository.save(new AuthSession(
				user, "device-" + suffix, "127.0.0.1", "JUnit", Instant.now().plusSeconds(3600)));
		String tokenHash = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
		RefreshToken refreshToken = refreshTokenRepository.save(new RefreshToken(
				session, user, tokenHash.substring(0, 64), UUID.randomUUID(), Instant.now().plusSeconds(86400)));
		passwordResetTokenRepository.save(new PasswordResetToken(
				user, UUID.randomUUID().toString().replace("-", "").repeat(2).substring(0, 64),
				Instant.now().plusSeconds(1800), "127.0.0.1"));
		loginAttemptRepository.save(new LoginAttempt(user, tokenHash.substring(0, 64),
				"127.0.0.1", "JUnit", true, null));
		AuditEvent event = auditEventRepository.save(new AuditEvent("USER", "MODEL_TEST", "SUCCESS"));

		assertNotNull(organization.getId());
		assertEquals(region.getId(), department.getRegion().getId());
		assertEquals(department.getId(), commune.getDepartment().getId());
		assertEquals(commune.getId(), village.getCommune().getId());
		assertEquals(project.getId(), assignment.getProject().getId());
		assertEquals(village.getId(), assignment.getVillage().getId());
		assertEquals(user.getId(), refreshToken.getUser().getId());
		assertEquals(1, assignmentRepository.findByUserId(user.getId()).size());
		assertEquals(1, sessionRepository.findByUserIdAndRevokedAtIsNull(user.getId()).size());
		assertTrue(refreshTokenRepository.findByTokenHash(tokenHash.substring(0, 64)).isPresent());
		assertFalse(passwordResetTokenRepository.findByUserId(user.getId()).isEmpty());
		assertEquals(1, loginAttemptRepository.findByUserId(user.getId()).size());
		assertNotNull(event.getId());
		assertNotNull(event.getOccurredAt());
	}
}
