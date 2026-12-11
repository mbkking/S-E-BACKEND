package com.ong.se.identity.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.domain.Permission;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.organization.domain.Organization;

/**
 * Provisionne les roles standard pour une organisation (copie depuis une organisation modele).
 */
@Service
public class RoleProvisioningService {

    private final RoleRepository roleRepository;

    public RoleProvisioningService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Transactional
    public void provisionForOrganization(Organization organization) {
        if (organization == null || organization.getId() == null) return;
        UUID orgId = organization.getId();
        if (!roleRepository.findByOrganizationIdOrderByCodeAsc(orgId).isEmpty()) {
            return; // already provisioned
        }
        // pick template roles from any other org (prefer one that has system roles)
        List<Role> templates = roleRepository.findAll().stream()
                .filter(r -> r.getOrganization() != null && !r.getOrganization().getId().equals(orgId))
                .filter(r -> r.getCode() == null || !r.getCode().toUpperCase(java.util.Locale.ROOT).startsWith("PLATFORM_"))
                .filter(r -> r.getOrganization().getCode() == null || !"BINOV_PLATFORM".equalsIgnoreCase(r.getOrganization().getCode()))
                .toList();
        // keep one template per code
        java.util.Map<String, Role> byCode = new java.util.LinkedHashMap<>();
        for (Role r : templates) {
            byCode.putIfAbsent(r.getCode().toUpperCase(java.util.Locale.ROOT), r);
        }
        for (Role template : byCode.values()) {
            Role copy = new Role(organization, template.getCode(), template.getName(), template.getDescription(), template.isSystem());
            for (Permission p : template.getPermissions()) {
                copy.addPermission(p);
            }
            roleRepository.save(copy);
        }
    }
}
