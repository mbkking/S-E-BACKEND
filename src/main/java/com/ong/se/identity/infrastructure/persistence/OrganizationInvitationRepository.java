package com.ong.se.identity.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.identity.domain.OrganizationInvitation;

public interface OrganizationInvitationRepository extends JpaRepository<OrganizationInvitation, UUID> {
	List<OrganizationInvitation> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
	Optional<OrganizationInvitation> findByTokenHash(String tokenHash);
	Optional<OrganizationInvitation> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
