// Entite JPA FormVersionEntity du module M4.
package com.ong.se.collection.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="form_versions")
public class FormVersionEntity {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="form_id", nullable=false) private FormEntity form;
 @Column(name="version_number", nullable=false) private int versionNumber;
 @Column(name="schema_json", nullable=false, columnDefinition="TEXT") private String schemaJson;
 @Column(name="published_at", nullable=false) private Instant publishedAt;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="published_by") private User publishedBy;
 protected FormVersionEntity(){}
 public FormVersionEntity(FormEntity form, int versionNumber, String schemaJson, User publishedBy){ this.form=form; this.versionNumber=versionNumber; this.schemaJson=schemaJson; this.publishedBy=publishedBy; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(publishedAt==null) publishedAt=Instant.now(); }
 public UUID getId(){return id;} public FormEntity getForm(){return form;} public int getVersionNumber(){return versionNumber;} public String getSchemaJson(){return schemaJson;} public Instant getPublishedAt(){return publishedAt;} public User getPublishedBy(){return publishedBy;}
}
