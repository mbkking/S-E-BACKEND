// Entite JPA HouseholdLineage (A2.8).
package com.ong.se.beneficiary.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name = "household_lineage")
public class HouseholdLineage {
 @Id private UUID id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "source_household_id", nullable = false) private Household sourceHousehold;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "target_household_id", nullable = false) private Household targetHousehold;
 @Column(name = "member_id") private UUID memberId;
 @Column(name = "beneficiary_id") private UUID beneficiaryId;
 @Column(name = "event_type", nullable = false, length = 30) private String eventType;
 @Column(columnDefinition = "TEXT") private String reason;
 @Column(name = "created_by") private UUID createdBy;
 @Column(name = "created_at", nullable = false) private Instant createdAt;
 protected HouseholdLineage() {}
 public HouseholdLineage(Household source, Household target, String eventType) { this.sourceHousehold = source; this.targetHousehold = target; this.eventType = eventType; }
 @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = Instant.now(); }
 public UUID getId() { return id; } public Household getSourceHousehold() { return sourceHousehold; } public Household getTargetHousehold() { return targetHousehold; }
 public UUID getMemberId() { return memberId; } public void setMemberId(UUID memberId) { this.memberId = memberId; }
 public UUID getBeneficiaryId() { return beneficiaryId; } public void setBeneficiaryId(UUID beneficiaryId) { this.beneficiaryId = beneficiaryId; }
 public String getEventType() { return eventType; } public String getReason() { return reason; } public void setReason(String reason) { this.reason = reason; }
 public UUID getCreatedBy() { return createdBy; } public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; } public Instant getCreatedAt() { return createdAt; }
}
