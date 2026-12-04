// Entite JPA Partner.
package com.ong.se.project.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="partners")
public class Partner {
 @Id private UUID id;
 @Column(nullable=false, length=200) private String name;
 @Column(name="contact_email", length=200) private String contactEmail;
 @Column(nullable=false) private boolean active = true;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected Partner() {}
 public Partner(String name){ this.name=name; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public String getName(){return name;} public void setName(String name){this.name=name;}
 public String getContactEmail(){return contactEmail;} public void setContactEmail(String contactEmail){this.contactEmail=contactEmail;}
 public boolean isActive(){return active;} public void setActive(boolean active){this.active=active;}
}
