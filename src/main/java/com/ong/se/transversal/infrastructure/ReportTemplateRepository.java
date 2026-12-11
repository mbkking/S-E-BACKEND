package com.ong.se.transversal.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.transversal.domain.ReportTemplate;

public interface ReportTemplateRepository extends JpaRepository<ReportTemplate, UUID> {
	Optional<ReportTemplate> findByCodeIgnoreCase(String code);
	List<ReportTemplate> findByActiveTrueOrderByNameAsc();
	List<ReportTemplate> findByReportTypeIgnoreCaseAndActiveTrueOrderByNameAsc(String reportType);
}
