// Entite JPA ImportJob du module M11.
package com.ong.se.transversal.domain;
import java.time.Instant; import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode; import org.hibernate.type.SqlTypes;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="import_jobs")
public class ImportJob {
 @Id private UUID id;
 @Column(name="import_type", nullable=false, length=80) private String importType;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private JobStatus status = JobStatus.PENDING;
 @Column(name="file_name", length=255) private String fileName;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="requested_by") private User requestedBy;
 @Column(name="total_rows", nullable=false) private int totalRows;
 @Column(name="accepted_rows", nullable=false) private int acceptedRows;
 @Column(name="rejected_rows", nullable=false) private int rejectedRows;
 @Column(name="warning_rows", nullable=false) private int warningRows;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name="errors", columnDefinition="jsonb", nullable=false) private String errors = "[]";
 @Column(name="error_report_key", length=500) private String errorReportKey;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="completed_at") private Instant completedAt;
 protected ImportJob() {}
 public ImportJob(String importType, String fileName){ this.importType=importType; this.fileName=fileName; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public String getImportType(){return importType;} public JobStatus getStatus(){return status;} public void setStatus(JobStatus status){this.status=status;}
 public String getFileName(){return fileName;} public User getRequestedBy(){return requestedBy;} public void setRequestedBy(User requestedBy){this.requestedBy=requestedBy;}
 public int getTotalRows(){return totalRows;} public void setTotalRows(int totalRows){this.totalRows=totalRows;} public int getAcceptedRows(){return acceptedRows;} public void setAcceptedRows(int acceptedRows){this.acceptedRows=acceptedRows;}
 public int getRejectedRows(){return rejectedRows;} public void setRejectedRows(int rejectedRows){this.rejectedRows=rejectedRows;} public int getWarningRows(){return warningRows;} public void setWarningRows(int warningRows){this.warningRows=warningRows;}
 public String getErrors(){return errors;} public void setErrors(String errors){this.errors=errors;} public String getErrorReportKey(){return errorReportKey;} public void setErrorReportKey(String errorReportKey){this.errorReportKey=errorReportKey;}
 public Instant getCreatedAt(){return createdAt;} public Instant getCompletedAt(){return completedAt;} public void setCompletedAt(Instant completedAt){this.completedAt=completedAt;}
}
