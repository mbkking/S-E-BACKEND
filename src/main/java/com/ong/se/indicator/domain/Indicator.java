// Entite JPA Indicator du module M3.
package com.ong.se.indicator.domain;
import java.math.BigDecimal; import java.time.Instant; import java.util.UUID;
import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name="indicators")
public class Indicator {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="project_id", nullable=false) private ProjectRef project;
 @Column(nullable=false, length=50) private String code;
 @Column(nullable=false, length=255) private String title;
 @Column(columnDefinition="TEXT") private String definition;
 @Column(length=30) private String level;
 @Column(length=50) private String unit;
 @Column(precision=19, scale=4) private BigDecimal baseline;
 @Column(length=30) private String frequency;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private IndicatorDirection direction = IndicatorDirection.INCREASE;
 @Column(name="calculation_method", nullable=false, length=50) private String calculationMethod = "SUM_VALIDATED";
 @Column(length=255) private String source;
 @Column(nullable=false) private boolean active = true;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 @Version @Column(nullable=false) private long version;
 protected Indicator(){}
 public Indicator(ProjectRef project, String code, String title){ this.project=project; this.code=code; this.title=title; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public ProjectRef getProject(){return project;} public String getCode(){return code;} public void setCode(String code){this.code=code;}
 public String getTitle(){return title;} public void setTitle(String title){this.title=title;} public String getDefinition(){return definition;} public void setDefinition(String definition){this.definition=definition;}
 public String getLevel(){return level;} public void setLevel(String level){this.level=level;} public String getUnit(){return unit;} public void setUnit(String unit){this.unit=unit;}
 public BigDecimal getBaseline(){return baseline;} public void setBaseline(BigDecimal baseline){this.baseline=baseline;} public String getFrequency(){return frequency;} public void setFrequency(String frequency){this.frequency=frequency;}
 public IndicatorDirection getDirection(){return direction;} public void setDirection(IndicatorDirection direction){this.direction=direction;}
 public String getCalculationMethod(){return calculationMethod;} public void setCalculationMethod(String calculationMethod){this.calculationMethod=calculationMethod;}
 public String getSource(){return source;} public void setSource(String source){this.source=source;} public boolean isActive(){return active;} public void setActive(boolean active){this.active=active;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;} public long getVersion(){return version;}
}
