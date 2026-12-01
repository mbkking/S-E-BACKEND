// Classe Java BootstrapAdminIntegrationTest du backend S&E.
package com.ong.se.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.bootstrap.BootstrapAdminService;
import com.ong.se.identity.infrastructure.bootstrap.BootstrapProperties;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest(properties = {
		"app.bootstrap.enabled=true",
		"app.bootstrap.organization-code=BOOT-ORG",
		"app.bootstrap.organization-name=Organisation Bootstrap",
		"app.bootstrap.admin-email=Bootstrap@Example.Test",
		"app.bootstrap.admin-password=Temp-pass-12345",
		"app.bootstrap.admin-first-name=Boot",
		"app.bootstrap.admin-last-name=Strap"
})
@Transactional
class BootstrapAdminIntegrationTest extends PostgresIntegrationTest {

	private static final String ADMIN_EMAIL = "bootstrap@example.test";

	private static final String TEMPORARY_PASSWORD = "Temp-pass-12345";

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private UserRoleAssignmentRepository assignmentRepository;

	@Autowired
	private AuditEventRepository auditEventRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private BootstrapAdminService bootstrapAdminService;

	@Autowired
	private BootstrapProperties bootstrapProperties;

	@Test
	void createsAdminWithHashedTemporaryPasswordAndAuditTrail() {
		User user = userRepository.findByEmail(ADMIN_EMAIL).orElseThrow();

		assertTrue(user.isActive());
		assertTrue(user.isMustChangePassword());
		assertTrue(user.getPasswordHash().startsWith("$argon2"));
		assertTrue(passwordEncoder.matches(TEMPORARY_PASSWORD, user.getPasswordHash()));
		assertEquals("BOOT-ORG", user.getOrganization().getCode());
		assertEquals(0, user.getFailedLoginAttempts());
		assertEquals(0, user.getAuthzVersion());

		List<UserRoleAssignment> assignments = assignmentRepository.findByUserId(user.getId());
		assertEquals(1, assignments.size());
		assertEquals("ADMIN", assignments.get(0).getRole().getCode());
		assertEquals("BOOT-ORG", assignments.get(0).getOrganization().getCode());

		List<AuditEvent> events = auditEventRepository.findByAction("BOOTSTRAP_ADMIN_CREATED");
		assertEquals(1, events.size());
		AuditEvent event = events.get(0);
		assertEquals("SYSTEM", event.getActorType());
		assertEquals("SUCCESS", event.getOutcome());
		assertEquals(user.getId().toString(), event.getEntityId());
		assertNotNull(event.getAfterData());
		assertTrue(event.getAfterData().contains("ADMIN"));
		assertFalse(event.getAfterData().contains(TEMPORARY_PASSWORD));
		assertFalse(event.getAfterData().contains(ADMIN_EMAIL));
	}

	@Test
	void isIdempotentWhenTheAdminAlreadyExists() {
		boolean created = bootstrapAdminService.bootstrap();

		assertFalse(created);
		assertTrue(userRepository.findByEmail(ADMIN_EMAIL).isPresent());
		User user = userRepository.findByEmail(ADMIN_EMAIL).orElseThrow();
		assertEquals(1, assignmentRepository.findByUserId(user.getId()).size());
		assertEquals(1, auditEventRepository.countByAction("BOOTSTRAP_ADMIN_CREATED"));
	}

	@Test
	void refusesAShortTemporaryPassword() {
		String original = bootstrapProperties.getAdminPassword();
		try {
			bootstrapProperties.setAdminPassword("too-short");
			IllegalStateException ex = org.junit.jupiter.api.Assertions.assertThrows(
					IllegalStateException.class, () -> bootstrapAdminService.bootstrap());
			assertTrue(ex.getMessage().contains("minimum"));
			assertFalse(ex.getMessage().contains("too-short"));
		}
		finally {
			bootstrapProperties.setAdminPassword(original);
		}
	}
}
