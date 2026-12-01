// Classe Java RoleRepository du backend S&E.
package com.ong.se.identity.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.identity.domain.Role;

public interface RoleRepository extends JpaRepository<Role, UUID> {

	Optional<Role> findByCode(String code);

	boolean existsByCode(String code);

	List<Role> findBySystemTrue();
}
