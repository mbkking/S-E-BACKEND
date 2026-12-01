// Classe Java OrganizationRepository du backend S&E.
package com.ong.se.organization.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.organization.domain.Organization;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {

	Optional<Organization> findByCode(String code);

	boolean existsByCode(String code);
}
