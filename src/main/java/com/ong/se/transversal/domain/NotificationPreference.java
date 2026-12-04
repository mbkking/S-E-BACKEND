// Entite JPA NotificationPreference du module M11.
package com.ong.se.transversal.domain;
import java.time.Instant; import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode; import org.hibernate.type.SqlTypes;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="notification_preferences")
public class NotificationPreference {
 @Id private UUID id;
 @OneToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id", nullable=false, unique=true) private User user;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name="preferences", columnDefinition="jsonb", nullable=false) private String preferences = "{}";
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected NotificationPreference() {}
 public NotificationPreference(User user, String preferences){ this.user=user; this.preferences=preferences; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public User getUser(){return user;} public String getPreferences(){return preferences;} public void setPreferences(String preferences){this.preferences=preferences;} public Instant getUpdatedAt(){return updatedAt;}
}
