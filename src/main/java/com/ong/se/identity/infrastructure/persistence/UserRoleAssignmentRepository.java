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

	/** Utilisateurs concernés par un changement de permissions d'un rôle (N-06). */
	@Query("select distinct a.user.id from UserRoleAssignment a where a.role.id = :roleId")
	List<UUID> findUserIdsByRoleId(@Param("roleId") UUID roleId);

	/**
	 * B-10 : nombre d'utilisateurs <strong>actifs</strong> détenant une
	 * permission par un rôle <em>autre</em> que celui examiné.
	 */
	@Query("""
			select count(distinct a.user.id)
			from UserRoleAssignment a
			join a.role r
			join r.permissions p
			where p.code = :code
			and a.user.active = true
			and r.id <> :roleId""")
	long countActiveUsersWithPermissionOutsideRole(@Param("code") String code, @Param("roleId") UUID roleId);

	/** B-10 : utilisateurs actifs détenant la permission, hors un utilisateur donné. */
	@Query("""
			select count(distinct a.user.id)
			from UserRoleAssignment a
			join a.role r
			join r.permissions p
			where p.code = :code
			and a.user.active = true
			and a.user.id <> :userId""")
	long countActiveUsersWithPermissionExcludingUser(@Param("code") String code, @Param("userId") UUID userId);

	/** B-10 : utilisateurs actifs détenant la permission via un rôle donné. */
	@Query("""
			select count(distinct a.user.id)
			from UserRoleAssignment a
			join a.role r
			join r.permissions p
			where p.code = :code
			and a.user.active = true
			and r.id = :roleId""")
	long countActiveUsersWithPermissionViaRole(@Param("code") String code, @Param("roleId") UUID roleId);

	/** B-10 : autres affectations (hors celle retirée) accordant la permission à l'utilisateur. */
	@Query("""
			select count(a.id)
			from UserRoleAssignment a
			join a.role r
			join r.permissions p
			where a.user.id = :userId
			and p.code = :code
			and a.id <> :excludeAssignmentId""")
	long countOtherAssignmentsGranting(@Param("userId") UUID userId, @Param("code") String code,
			@Param("excludeAssignmentId") UUID excludeAssignmentId);
}
