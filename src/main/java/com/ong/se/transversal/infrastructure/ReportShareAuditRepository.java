package com.ong.se.transversal.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.transversal.domain.ReportShareAudit;

public interface ReportShareAuditRepository extends JpaRepository<ReportShareAudit, UUID> {
    List<ReportShareAudit> findByReportIdOrderByCreatedAtDesc(UUID reportId);
}
