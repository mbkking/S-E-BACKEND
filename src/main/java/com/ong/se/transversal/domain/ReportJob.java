// Entite JPA ReportJob du module M11.
package com.ong.se.transversal.domain;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode; import org.hibernate.type.SqlTypes;
import com.ong.se.identity.domain.User; import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name="report_jobs")
public class ReportJob {
 @Id private UUID id;
 @Column(name="report_type", nullable=false, length=80) private String reportType;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="project_id") private ProjectRef project;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name="filters", columnDefinition="jsonb", nullable=false) private String filters = "{}";
 @Column(name="period_start") private LocalDate periodStart;
 @Column(name="period_end") private LocalDate periodEnd;
 @Column(nullable=false, length=20) private String format;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private JobStatus status = JobStatus.PENDING;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="requested_by") private User requestedBy;
 @Column(name="file_name", length=255) private String fileName;
 @Column(name="content_type", length=120) private String contentType;
 @Column(name="storage_key", length=500) private String storageKey;
 @Column(name="error_message", columnDefinition="TEXT") private String errorMessage;
 @Column(name="published_at") private Instant publishedAt;
 @Column(name="extraction_date") private Instant extractionDate;
 @Column(name="calculation_version", length=80) private String calculationVersion;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="organization_id") private com.ong.se.organization.domain.Organization organization;
 @Column(name="started_at") private Instant startedAt;
 @Column(name="cancelled_at") private Instant cancelledAt;
 @Column(name="cancel_reason", columnDefinition="TEXT") private String cancelReason;
 @Column(name="progress_percent", nullable=false) private int progressPercent;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name="result_summary", columnDefinition="jsonb", nullable=false) private String resultSummary = "{}";
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="completed_at") private Instant completedAt;
 @Column(name="workflow_status", nullable=false, length=30) private String workflowStatus = "DRAFT";
 @Column(name="submitted_at") private Instant submittedAt;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="reviewed_by") private User reviewedBy;
 @Column(name="review_comment", columnDefinition="TEXT") private String reviewComment;
 @Column(name="approved_at") private Instant approvedAt;
 @Column(name="rejected_at") private Instant rejectedAt;

 @Column(name="template_code", length=80) private String templateCode;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name="sections", columnDefinition="jsonb", nullable=false) private String sections = "[]";
 protected ReportJob() {}
 public ReportJob(String reportType, String format){ this.reportType=reportType; this.format=format; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public String getReportType(){return reportType;} public ProjectRef getProject(){return project;} public void setProject(ProjectRef project){this.project=project;}
 public String getFilters(){return filters;} public void setFilters(String filters){this.filters=filters;} public LocalDate getPeriodStart(){return periodStart;} public void setPeriodStart(LocalDate periodStart){this.periodStart=periodStart;}
 public LocalDate getPeriodEnd(){return periodEnd;} public void setPeriodEnd(LocalDate periodEnd){this.periodEnd=periodEnd;} public String getFormat(){return format;} public JobStatus getStatus(){return status;} public void setStatus(JobStatus status){this.status=status;}
 public User getRequestedBy(){return requestedBy;} public void setRequestedBy(User requestedBy){this.requestedBy=requestedBy;} public String getFileName(){return fileName;} public void setFileName(String fileName){this.fileName=fileName;}
 public String getContentType(){return contentType;} public void setContentType(String contentType){this.contentType=contentType;} public String getStorageKey(){return storageKey;} public void setStorageKey(String storageKey){this.storageKey=storageKey;}
 public String getErrorMessage(){return errorMessage;} public void setErrorMessage(String errorMessage){this.errorMessage=errorMessage;} public Instant getPublishedAt(){return publishedAt;} public void setPublishedAt(Instant publishedAt){this.publishedAt=publishedAt;}
 public Instant getExtractionDate(){return extractionDate;} public void setExtractionDate(Instant extractionDate){this.extractionDate=extractionDate;} public String getCalculationVersion(){return calculationVersion;} public void setCalculationVersion(String calculationVersion){this.calculationVersion=calculationVersion;}
 public Instant getCreatedAt(){return createdAt;} public Instant getCompletedAt(){return completedAt;} public void setCompletedAt(Instant completedAt){this.completedAt=completedAt;}
 public String getWorkflowStatus(){return workflowStatus;} public void setWorkflowStatus(String workflowStatus){this.workflowStatus=workflowStatus;}
 public Instant getSubmittedAt(){return submittedAt;} public void setSubmittedAt(Instant submittedAt){this.submittedAt=submittedAt;}
 public User getReviewedBy(){return reviewedBy;} public void setReviewedBy(User reviewedBy){this.reviewedBy=reviewedBy;}
 public String getReviewComment(){return reviewComment;} public void setReviewComment(String reviewComment){this.reviewComment=reviewComment;}
 public Instant getApprovedAt(){return approvedAt;} public void setApprovedAt(Instant approvedAt){this.approvedAt=approvedAt;}
 public Instant getRejectedAt(){return rejectedAt;} public void setRejectedAt(Instant rejectedAt){this.rejectedAt=rejectedAt;}
 public String getTemplateCode(){return templateCode;} public void setTemplateCode(String templateCode){this.templateCode=templateCode;}
 public String getSections(){return sections;} public void setSections(String sections){this.sections=sections;}
 public com.ong.se.organization.domain.Organization getOrganization(){return organization;} public void setOrganization(com.ong.se.organization.domain.Organization organization){this.organization=organization;}
 public Instant getStartedAt(){return startedAt;} public void setStartedAt(Instant startedAt){this.startedAt=startedAt;}
 public Instant getCancelledAt(){return cancelledAt;} public void setCancelledAt(Instant cancelledAt){this.cancelledAt=cancelledAt;}
 public String getCancelReason(){return cancelReason;} public void setCancelReason(String cancelReason){this.cancelReason=cancelReason;}
 public int getProgressPercent(){return progressPercent;} public void setProgressPercent(int progressPercent){this.progressPercent=progressPercent;}
 public String getResultSummary(){return resultSummary;} public void setResultSummary(String resultSummary){this.resultSummary=resultSummary;}
}
