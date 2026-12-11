package com.ong.se.platform.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.organization.domain.Organization;

import jakarta.persistence.*;

@Entity
@Table(name = "platform_clients")
public class PlatformClient {
    @Id private UUID id;
    @OneToOne(fetch = FetchType.LAZY) @JoinColumn(name = "organization_id", nullable = false, unique = true)
    private Organization organization;
    @Column(name = "display_name", nullable = false) private String displayName;
    @Column(name = "contact_email") private String contactEmail;
    @Column(nullable = false) private String status = "ACTIVE";
    @Column(name = "provisioned_at", nullable = false) private Instant provisionedAt;
    @Column(name = "provisioned_by") private UUID provisionedBy;
    @Column(columnDefinition = "TEXT") private String notes;

    protected PlatformClient() {}
    public PlatformClient(Organization organization, String displayName, String contactEmail, UUID provisionedBy) {
        this.organization = organization; this.displayName = displayName; this.contactEmail = contactEmail; this.provisionedBy = provisionedBy;
    }
    @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(provisionedAt==null) provisionedAt=Instant.now(); if(status==null) status="ACTIVE"; }
    public UUID getId(){return id;} public Organization getOrganization(){return organization;} public String getDisplayName(){return displayName;} public void setDisplayName(String displayName){this.displayName=displayName;}
    public String getContactEmail(){return contactEmail;} public void setContactEmail(String contactEmail){this.contactEmail=contactEmail;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public Instant getProvisionedAt(){return provisionedAt;} public UUID getProvisionedBy(){return provisionedBy;} public String getNotes(){return notes;} public void setNotes(String notes){this.notes=notes;}
}
