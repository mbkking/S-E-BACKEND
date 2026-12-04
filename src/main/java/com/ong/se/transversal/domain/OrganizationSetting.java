// Entite JPA OrganizationSetting du module M11.
package com.ong.se.transversal.domain;
import java.time.Instant; import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode; import org.hibernate.type.SqlTypes;
import com.ong.se.identity.domain.User; import com.ong.se.organization.domain.Organization;
import jakarta.persistence.*;
@Entity @Table(name="organization_settings")
public class OrganizationSetting {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="organization_id") private Organization organization;
 @Column(name="setting_key", nullable=false, length=120) private String settingKey;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name="setting_value", columnDefinition="jsonb", nullable=false) private String settingValue = "{}";
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="updated_by") private User updatedBy;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected OrganizationSetting() {}
 public OrganizationSetting(String settingKey, String settingValue){ this.settingKey=settingKey; this.settingValue=settingValue; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public Organization getOrganization(){return organization;} public void setOrganization(Organization organization){this.organization=organization;}
 public String getSettingKey(){return settingKey;} public String getSettingValue(){return settingValue;} public void setSettingValue(String settingValue){this.settingValue=settingValue;}
 public User getUpdatedBy(){return updatedBy;} public void setUpdatedBy(User updatedBy){this.updatedBy=updatedBy;} public Instant getUpdatedAt(){return updatedAt;}
}
