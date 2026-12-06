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
 @Column(name="file_sha256", length=64) private String fileSha256;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="organization_id") private com.ong.se.organization.domain.Organization organization;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="project_id") private com.ong.se.project.domain.ProjectRef project;
 @Column(name="started_at") private Instant startedAt;
 @Column(name="cancelled_at") private Instant cancelledAt;
 @Column(name="cancel_reason", columnDefinition="TEXT") private String cancelReason;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name="result_summary", columnDefinition="jsonb", nullable=false) private String resultSummary = "{}";
 @Column(name="error_message", columnDefinition="TEXT") private String errorMessage;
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
 public String getFileSha256(){return fileSha256;} public void setFileSha256(String fileSha256){this.fileSha256=fileSha256;}
 public com.ong.se.organization.domain.Organization getOrganization(){return organization;} public void setOrganization(com.ong.se.organization.domain.Organization organization){this.organization=organization;}
 public com.ong.se.project.domain.ProjectRef getProject(){return project;} public void setProject(com.ong.se.project.domain.ProjectRef project){this.project=project;}
 public Instant getStartedAt(){return startedAt;} public void setStartedAt(Instant startedAt){this.startedAt=startedAt;}
 public Instant getCancelledAt(){return cancelledAt;} public void setCancelledAt(Instant cancelledAt){this.cancelledAt=cancelledAt;}
 public String getCancelReason(){return cancelReason;} public void setCancelReason(String cancelReason){this.cancelReason=cancelReason;}
 public String getResultSummary(){return resultSummary;} public void setResultSummary(String resultSummary){this.resultSummary=resultSummary;}
 public String getErrorMessage(){return errorMessage;} public void setErrorMessage(String errorMessage){this.errorMessage=errorMessage;}
 public Instant getCreatedAt(){return createdAt;} public Instant getCompletedAt(){return completedAt;} public void setCompletedAt(Instant completedAt){this.completedAt=completedAt;}
}
