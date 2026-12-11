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
    @Column(name = "acronym") private String acronym;
    @Column(name = "organization_type") private String organizationType;
    @Column(name = "country") private String country;
    @Column(name = "city") private String city;
    @Column(name = "address", columnDefinition = "TEXT") private String address;
    @Column(name = "contact_email") private String contactEmail;
    @Column(name = "phone") private String phone;
    @Column(name = "website") private String website;
    @Column(name = "contact_name") private String contactName;
    @Column(name = "contact_role") private String contactRole;
    @Column(name = "contact_person_email") private String contactPersonEmail;
    @Column(name = "contact_phone") private String contactPhone;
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
    public String getAcronym(){return acronym;} public void setAcronym(String acronym){this.acronym=acronym;}
    public String getOrganizationType(){return organizationType;} public void setOrganizationType(String organizationType){this.organizationType=organizationType;}
    public String getCountry(){return country;} public void setCountry(String country){this.country=country;}
    public String getCity(){return city;} public void setCity(String city){this.city=city;}
    public String getAddress(){return address;} public void setAddress(String address){this.address=address;}
    public String getContactEmail(){return contactEmail;} public void setContactEmail(String contactEmail){this.contactEmail=contactEmail;}
    public String getPhone(){return phone;} public void setPhone(String phone){this.phone=phone;}
    public String getWebsite(){return website;} public void setWebsite(String website){this.website=website;}
    public String getContactName(){return contactName;} public void setContactName(String contactName){this.contactName=contactName;}
    public String getContactRole(){return contactRole;} public void setContactRole(String contactRole){this.contactRole=contactRole;}
    public String getContactPersonEmail(){return contactPersonEmail;} public void setContactPersonEmail(String contactPersonEmail){this.contactPersonEmail=contactPersonEmail;}
    public String getContactPhone(){return contactPhone;} public void setContactPhone(String contactPhone){this.contactPhone=contactPhone;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public Instant getProvisionedAt(){return provisionedAt;} public UUID getProvisionedBy(){return provisionedBy;} public String getNotes(){return notes;} public void setNotes(String notes){this.notes=notes;}
}
