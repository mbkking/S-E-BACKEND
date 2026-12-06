package com.ong.se.transversal.domain;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.ong.se.identity.domain.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "report_share_audit")
public class ReportShareAudit {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_share_id")
    private ReportShare reportShare;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", nullable = false)
    private ReportJob report;
    @Column(nullable = false, length = 30)
    private String action;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details", columnDefinition = "jsonb", nullable = false)
    private String details = "{}";
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ReportShareAudit() {
    }

    public ReportShareAudit(ReportJob report, String action) {
        this.report = report;
        this.action = action;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (details == null) {
            details = "{}";
        }
    }

    public UUID getId() { return id; }
    public ReportShare getReportShare() { return reportShare; }
    public void setReportShare(ReportShare reportShare) { this.reportShare = reportShare; }
    public ReportJob getReport() { return report; }
    public String getAction() { return action; }
    public User getActor() { return actor; }
    public void setActor(User actor) { this.actor = actor; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public Instant getCreatedAt() { return createdAt; }
}
