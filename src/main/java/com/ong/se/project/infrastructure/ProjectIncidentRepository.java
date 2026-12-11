package com.ong.se.project.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.project.domain.ProjectIncident;

public interface ProjectIncidentRepository extends JpaRepository<ProjectIncident, UUID> {

	List<ProjectIncident> findByProjectIdOrderByCreatedAtDesc(UUID projectId);

	Optional<ProjectIncident> findByIdAndProjectId(UUID id, UUID projectId);

	@Query("""
			select i from ProjectIncident i
			where i.project.id = :projectId
			  and (:status is null or i.status = :status)
			  and (:severity is null or i.severity = :severity)
			  and (:fromDate is null or (i.incidentDate is not null and i.incidentDate >= :fromDate))
			  and (:toDate is null or (i.incidentDate is not null and i.incidentDate <= :toDate))
			order by i.createdAt desc
			""")
	List<ProjectIncident> search(@Param("projectId") UUID projectId,
			@Param("status") String status,
			@Param("severity") String severity,
			@Param("fromDate") LocalDate fromDate,
			@Param("toDate") LocalDate toDate);
}
