// Entite JPA ImportJobEntity : historique d'un import CSV/Excel de collectes (M4).
package com.ong.se.collection.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.identity.domain.User;

import jakarta.persistence.*;

@Entity @Table(name = "collection_import_jobs")
public class ImportJobEntity {
    @Id private UUID id;
    @Column(name = "file_sha256", nullable = false, length = 64) private String fileSha256;
    @Column(nullable = false, length = 255) private String filename;
    @Column(name = "form_id", nullable = false) private UUID formId;
    @Column(name = "project_id", nullable = false) private UUID projectId;
    @Column(nullable = false, length = 20) private String status = "COMPLETED";
    @Column(name = "total_rows", nullable = false) private int totalRows;
    @Column(name = "imported_rows", nullable = false) private int importedRows;
    @Column(name = "duplicate_rows", nullable = false) private int duplicateRows;
    @Column(name = "error_rows", nullable = false) private int errorRows;
    @Column(name = "errors_json", columnDefinition = "TEXT") private String errorsJson;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "created_by") private User createdBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "finished_at") private Instant finishedAt;

    protected ImportJobEntity() {}

    public ImportJobEntity(String fileSha256, String filename, UUID formId, UUID projectId, User createdBy) {
        this.fileSha256 = fileSha256;
        this.filename = filename;
        this.formId = formId;
        this.projectId = projectId;
        this.createdBy = createdBy;
    }

    @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public String getFileSha256() { return fileSha256; }
    public String getFilename() { return filename; }
    public UUID getFormId() { return formId; }
    public UUID getProjectId() { return projectId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getTotalRows() { return totalRows; }
    public void setTotalRows(int totalRows) { this.totalRows = totalRows; }
    public int getImportedRows() { return importedRows; }
    public void setImportedRows(int importedRows) { this.importedRows = importedRows; }
    public int getDuplicateRows() { return duplicateRows; }
    public void setDuplicateRows(int duplicateRows) { this.duplicateRows = duplicateRows; }
    public int getErrorRows() { return errorRows; }
    public void setErrorRows(int errorRows) { this.errorRows = errorRows; }
    public String getErrorsJson() { return errorsJson; }
    public void setErrorsJson(String errorsJson) { this.errorsJson = errorsJson; }
    public User getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
}
