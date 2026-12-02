// Entite JPA IndicatorDisaggregation du module M3.
package com.ong.se.indicator.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="indicator_disaggregations")
public class IndicatorDisaggregation {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="indicator_id", nullable=false) private Indicator indicator;
 @Column(nullable=false, length=100) private String dimension;
 @Column(name="values_json", columnDefinition="TEXT") private String valuesJson;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected IndicatorDisaggregation(){}
 public IndicatorDisaggregation(Indicator indicator, String dimension){ this.indicator=indicator; this.dimension=dimension; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public Indicator getIndicator(){return indicator;} public String getDimension(){return dimension;} public void setDimension(String dimension){this.dimension=dimension;}
 public String getValuesJson(){return valuesJson;} public void setValuesJson(String valuesJson){this.valuesJson=valuesJson;} public Instant getCreatedAt(){return createdAt;}
}
