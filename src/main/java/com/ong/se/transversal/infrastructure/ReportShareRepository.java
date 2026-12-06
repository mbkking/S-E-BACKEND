package com.ong.se.transversal.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.ong.se.transversal.domain.ReportShare;

public interface ReportShareRepository extends JpaRepository<ReportShare, UUID> {
    List<ReportShare> findByReportIdOrderByCreatedAtDesc(UUID reportId);

    @Query("select s from ReportShare s where s.report.id = :reportId and s.revokedAt is null and (s.expiresAt is null or s.expiresAt > CURRENT_TIMESTAMP) and (s.targetUser.id = :userId or s.targetRoleCode in :roleCodes)")
    List<ReportShare> findActiveForUser(UUID reportId, UUID userId, List<String> roleCodes);

    Optional<ReportShare> findByIdAndReportId(UUID id, UUID reportId);
}
