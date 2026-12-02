// Entite JPA IndicatorRealisation du module M3.
package com.ong.se.indicator.domain;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="indicator_realisations")
public class IndicatorRealisation {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="indicator_id", nullable=false) private Indicator indicator;
 @Column(name="period_start") private LocalDate periodStart;
 @Column(name="period_end") private LocalDate periodEnd;
 @Column(nullable=false, precision=19, scale=4) private BigDecimal value;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private IndicatorRealisationStatus status = IndicatorRealisationStatus.DRAFT;
 @Column(length=255) private String source;
 @Column(nullable=false) private boolean manual = true;
 @Column(name="zone_label", length=255) private String zoneLabel;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="submitted_by") private User submittedBy;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="validated_by") private User validatedBy;
 @Column(name="rejection_reason", columnDefinition="TEXT") private String rejectionReason;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 @Version @Column(nullable=false) private long version;
 protected IndicatorRealisation(){}
 public IndicatorRealisation(Indicator indicator, BigDecimal value){ this.indicator=indicator; this.value=value; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public Indicator getIndicator(){return indicator;} public LocalDate getPeriodStart(){return periodStart;} public void setPeriodStart(LocalDate periodStart){this.periodStart=periodStart;}
 public LocalDate getPeriodEnd(){return periodEnd;} public void setPeriodEnd(LocalDate periodEnd){this.periodEnd=periodEnd;} public BigDecimal getValue(){return value;} public void setValue(BigDecimal value){this.value=value;}
 public IndicatorRealisationStatus getStatus(){return status;} public void setStatus(IndicatorRealisationStatus status){this.status=status;}
 public String getSource(){return source;} public void setSource(String source){this.source=source;} public boolean isManual(){return manual;} public void setManual(boolean manual){this.manual=manual;}
 public String getZoneLabel(){return zoneLabel;} public void setZoneLabel(String zoneLabel){this.zoneLabel=zoneLabel;}
 public User getSubmittedBy(){return submittedBy;} public void setSubmittedBy(User submittedBy){this.submittedBy=submittedBy;}
 public User getValidatedBy(){return validatedBy;} public void setValidatedBy(User validatedBy){this.validatedBy=validatedBy;}
 public String getRejectionReason(){return rejectionReason;} public void setRejectionReason(String rejectionReason){this.rejectionReason=rejectionReason;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;} public long getVersion(){return version;}
}
