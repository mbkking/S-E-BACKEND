// Entite JPA Household du module M8.
package com.ong.se.beneficiary.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.organization.domain.Organization;
import com.ong.se.reference.domain.Village;
import jakarta.persistence.*;
@Entity @Table(name="households")
public class Household {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="organization_id", nullable=false) private Organization organization;
 @Column(name="household_code", length=100) private String householdCode;
 @Column(name="head_name", length=255) private String headName;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="village_id") private Village village;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected Household() {}
 public Household(Organization organization){ this.organization=organization; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public Organization getOrganization(){return organization;} public String getHouseholdCode(){return householdCode;} public void setHouseholdCode(String householdCode){this.householdCode=householdCode;}
 public String getHeadName(){return headName;} public void setHeadName(String headName){this.headName=headName;} public Village getVillage(){return village;} public void setVillage(Village village){this.village=village;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
