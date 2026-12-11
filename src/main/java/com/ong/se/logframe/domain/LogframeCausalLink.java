package com.ong.se.logframe.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "logframe_causal_links")
public class LogframeCausalLink {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "logframe_id", nullable = false)
    private Logframe logframe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_result_id", nullable = false)
    private LogframeResult sourceResult;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_result_id", nullable = false)
    private LogframeResult targetResult;

    @Column(name = "link_type", nullable = false, length = 50)
    private String linkType = "CONTRIBUE_A";

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "created_by")
    private UUID createdBy;

    protected LogframeCausalLink() {
    }

    public LogframeCausalLink(Logframe logframe, LogframeResult sourceResult, LogframeResult targetResult,
            String linkType, String description, UUID createdBy) {
        this.logframe = logframe;
        this.sourceResult = sourceResult;
        this.targetResult = targetResult;
        this.linkType = (linkType == null || linkType.isBlank()) ? "CONTRIBUE_A" : linkType.trim().toUpperCase();
        this.description = description;
        this.createdBy = createdBy;
    }

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
        if (linkType == null || linkType.isBlank()) linkType = "CONTRIBUE_A";
    }

    public UUID getId() { return id; }
    public Logframe getLogframe() { return logframe; }
    public LogframeResult getSourceResult() { return sourceResult; }
    public LogframeResult getTargetResult() { return targetResult; }
    public String getLinkType() { return linkType; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getCreatedBy() { return createdBy; }
}
