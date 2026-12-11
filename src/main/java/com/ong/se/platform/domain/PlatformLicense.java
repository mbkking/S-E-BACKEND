package com.ong.se.platform.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "platform_licenses")
public class PlatformLicense {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="client_id", nullable=false) private PlatformClient client;
    @Column(name="plan_code", nullable=false) private String planCode;
    @Column(nullable=false) private String status = "ACTIVE";
    @Column(name="starts_at") private LocalDate startsAt;
    @Column(name="ends_at") private LocalDate endsAt;
    @Column(name="max_users") private Integer maxUsers;
    @Column(columnDefinition="TEXT") private String notes;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected PlatformLicense() {}
    public PlatformLicense(PlatformClient client, String planCode){ this.client=client; this.planCode=planCode; }
    @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; updatedAt=now; if(status==null) status="ACTIVE"; }
    @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
    public UUID getId(){return id;} public PlatformClient getClient(){return client;} public String getPlanCode(){return planCode;} public void setPlanCode(String planCode){this.planCode=planCode;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;} public LocalDate getStartsAt(){return startsAt;} public void setStartsAt(LocalDate startsAt){this.startsAt=startsAt;}
    public LocalDate getEndsAt(){return endsAt;} public void setEndsAt(LocalDate endsAt){this.endsAt=endsAt;} public Integer getMaxUsers(){return maxUsers;} public void setMaxUsers(Integer maxUsers){this.maxUsers=maxUsers;}
    public String getNotes(){return notes;} public void setNotes(String notes){this.notes=notes;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
