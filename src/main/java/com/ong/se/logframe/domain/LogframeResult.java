// Entite JPA LogframeResult du module M2.
package com.ong.se.logframe.domain;
import java.time.Instant; import java.util.HashSet; import java.util.Set; import java.util.UUID;
import com.ong.se.project.domain.ProjectActivity;
import jakarta.persistence.*;
@Entity @Table(name = "logframe_results")
public class LogframeResult {
 @Id private UUID id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "logframe_id", nullable = false) private Logframe logframe;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "parent_result_id") private LogframeResult parentResult;
 @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private LogframeResultLevel level;
 @Column(length = 50) private String code;
 @Column(nullable = false, length = 500) private String title;
 @Column(columnDefinition = "TEXT") private String description;
 @Column(name = "sort_order", nullable = false) private int sortOrder;
 @ManyToMany @JoinTable(name = "logframe_result_activities", joinColumns = @JoinColumn(name = "result_id"), inverseJoinColumns = @JoinColumn(name = "activity_id"))
 private Set<ProjectActivity> activities = new HashSet<>();
 @ElementCollection @CollectionTable(name = "logframe_result_indicators", joinColumns = @JoinColumn(name = "result_id")) @Column(name = "indicator_id")
 private Set<UUID> indicatorIds = new HashSet<>();
 @ElementCollection @CollectionTable(name = "logframe_result_risks", joinColumns = @JoinColumn(name = "result_id")) @Column(name = "risk_id")
 private Set<UUID> riskIds = new HashSet<>();
 @Column(name = "created_at", nullable = false) private Instant createdAt;
 @Column(name = "updated_at", nullable = false) private Instant updatedAt;
 protected LogframeResult() {}
 public LogframeResult(Logframe logframe, LogframeResultLevel level, String title){ this.logframe=logframe; this.level=level; this.title=title; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){ return id; } public Logframe getLogframe(){ return logframe; } public LogframeResult getParentResult(){ return parentResult; } public void setParentResult(LogframeResult p){ parentResult=p; }
 public LogframeResultLevel getLevel(){ return level; } public void setLevel(LogframeResultLevel level){ this.level=level; }
 public String getCode(){ return code; } public void setCode(String code){ this.code=code; }
 public String getTitle(){ return title; } public void setTitle(String title){ this.title=title; }
 public String getDescription(){ return description; } public void setDescription(String description){ this.description=description; }
 public int getSortOrder(){ return sortOrder; } public void setSortOrder(int sortOrder){ this.sortOrder=sortOrder; }
 public Set<ProjectActivity> getActivities(){ return activities; } public Set<UUID> getIndicatorIds(){ return indicatorIds; } public Set<UUID> getRiskIds(){ return riskIds; }
 public Instant getCreatedAt(){ return createdAt; } public Instant getUpdatedAt(){ return updatedAt; }
}
