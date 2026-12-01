package com.ong.se.identity.infrastructure.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.identity.domain.UserRoleAssignment;

public interface UserRoleAssignmentRepository extends JpaRepository<UserRoleAssignment, UUID> {

	List<UserRoleAssignment> findByUserId(UUID userId);

	boolean existsByUserIdAndRoleIdAndOrganizationId(UUID userId, UUID roleId, UUID organizationId);

	@Query("select distinct a.role.code from UserRoleAssignment a where a.user.id = :userId order by a.role.code")
	List<String> findRoleCodesByUserId(@Param("userId") UUID userId);

	/**
	 * Union des permissions effectives (E5, N-06) : codes des permissions des
	 * rôles des affectations de l'utilisateur.
	 */
	@Query("""
			select distinct p.code
			from UserRoleAssignment a
			join a.role r
			join r.permissions p
			where a.user.id = :userId
			order by p.code""")
	List<String> findPermissionCodesByUserId(@Param("userId") UUID userId);
}
