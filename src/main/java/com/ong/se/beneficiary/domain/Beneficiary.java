// Entite JPA Beneficiary du module M8.
package com.ong.se.beneficiary.domain;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import com.ong.se.organization.domain.Organization;
import com.ong.se.reference.domain.Village;
import jakarta.persistence.*;
@Entity @Table(name="beneficiaries")
public class Beneficiary {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="organization_id", nullable=false) private Organization organization;
 @Column(name="full_name", nullable=false, length=255) private String fullName;
 @Column(name="birth_date") private LocalDate birthDate;
 @Column(length=30) private String gender;
 @Column(length=50) private String phone;
 @Column(name="national_id_ref", length=100) private String nationalIdRef;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="village_id") private Village village;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected Beneficiary() {}
 public Beneficiary(Organization organization, String fullName){ this.organization=organization; this.fullName=fullName; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public Organization getOrganization(){return organization;} public String getFullName(){return fullName;} public void setFullName(String fullName){this.fullName=fullName;}
 public LocalDate getBirthDate(){return birthDate;} public void setBirthDate(LocalDate birthDate){this.birthDate=birthDate;}
 public String getGender(){return gender;} public void setGender(String gender){this.gender=gender;} public String getPhone(){return phone;} public void setPhone(String phone){this.phone=phone;} public void setNationalIdRef(String nationalIdRef){this.nationalIdRef=nationalIdRef;}
 public String getNationalIdRef(){return nationalIdRef;} public void setNationalIdRef(String nationalIdRef){this.nationalIdRef=nationalIdRef;}
 public Village getVillage(){return village;} public void setVillage(Village village){this.village=village;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
