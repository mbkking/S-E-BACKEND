// Classe Java RoleRepository du backend S&E.
package com.ong.se.identity.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.ong.se.identity.domain.Role;

public interface RoleRepository extends JpaRepository<Role, UUID> {

	Optional<Role> findFirstByCodeOrderByCreatedAtAsc(String code);

	default Optional<Role> findByCode(String code) {
		return findFirstByCodeOrderByCreatedAtAsc(code);
	}

	boolean existsByCode(String code);

	List<Role> findBySystemTrue();

	Optional<Role> findByCodeAndOrganizationId(String code, UUID organizationId);

	boolean existsByCodeAndOrganizationId(String code, UUID organizationId);

	List<Role> findByOrganizationIdOrderByCodeAsc(UUID organizationId);

	Optional<Role> findByIdAndOrganizationId(UUID id, UUID organizationId);

	List<Role> findBySystemTrueAndOrganizationId(UUID organizationId);

	@Query("select distinct r from Role r left join fetch r.permissions")
	List<Role> findAllWithPermissions();
}
