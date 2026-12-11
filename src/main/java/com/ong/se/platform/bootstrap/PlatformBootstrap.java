package com.ong.se.platform.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.application.PasswordPolicy;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;

@Component
public class PlatformBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(PlatformBootstrap.class);

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleAssignmentRepository assignmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;

    @Value("${platform.bootstrap.enabled:true}")
    private boolean enabled;
    @Value("${platform.bootstrap.email:platform@binov.local}")
    private String email;
    @Value("${platform.bootstrap.password:Platform@2026!}")
    private String password;
    @Value("${platform.bootstrap.first-name:Platform}")
    private String firstName;
    @Value("${platform.bootstrap.last-name:Admin}")
    private String lastName;

    public PlatformBootstrap(OrganizationRepository organizationRepository, UserRepository userRepository,
            RoleRepository roleRepository, UserRoleAssignmentRepository assignmentRepository,
            PasswordEncoder passwordEncoder, PasswordPolicy passwordPolicy) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.assignmentRepository = assignmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) return;
        Organization org = organizationRepository.findByCode("BINOV_PLATFORM").orElse(null);
        if (org == null) return;
        Role role = roleRepository.findByOrganizationIdOrderByCodeAsc(org.getId()).stream()
                .filter(r -> "PLATFORM_ADMIN".equalsIgnoreCase(r.getCode())).findFirst().orElse(null);
        if (role == null) return;
        boolean hasPlatformAdmin = assignmentRepository.findAll().stream()
                .anyMatch(a -> a.getRole() != null && a.getRole().getId().equals(role.getId()));
        if (hasPlatformAdmin) return;
        String normalized = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalized).orElse(null);
        if (user == null) {
            passwordPolicy.validate(password, "password");
            user = new User(org, normalized, firstName, lastName, passwordEncoder.encode(password));
            user.setMustChangePassword(false);
            userRepository.save(user);
        }
        boolean assigned = assignmentRepository.findByUserId(user.getId()).stream().anyMatch(a -> a.getRole()!=null && a.getRole().getId().equals(role.getId()));
        if (!assigned) {
            assignmentRepository.save(new UserRoleAssignment(user, role, org, null, null, null, null, null, user.getId()));
        }
        log.info("Platform admin bootstrap ensured for {}", normalized);
    }
}
