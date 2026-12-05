// Repository JPA ProjectPartner.
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.project.domain.ProjectPartner;
import com.ong.se.project.domain.ProjectStatus;

public interface ProjectPartnerRepository extends JpaRepository<ProjectPartner, UUID> {

	List<ProjectPartner> findByProjectIdAndActiveTrue(UUID projectId);

	Optional<ProjectPartner> findByProjectIdAndPartnerId(UUID projectId, UUID partnerId);

	long countByPartner_IdAndActiveTrue(UUID partnerId);

	@Query("""
			select count(pp)
			from ProjectPartner pp
			where pp.partner.id = :partnerId
			  and pp.active = true
			  and pp.project.status <> :closedStatus""")
	long countActiveLinksOnOpenProjects(@Param("partnerId") UUID partnerId,
			@Param("closedStatus") ProjectStatus closedStatus);
}
