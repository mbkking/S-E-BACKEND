package com.ong.se.platform.domain;
import java.time.Instant; import java.util.UUID; import jakarta.persistence.*;
@Entity @Table(name="platform_modules")
public class PlatformModule {
    @Id private UUID id;
    @Column(nullable=false, unique=true) private String code;
    @Column(nullable=false) private String name;
    @Column(columnDefinition="TEXT") private String description;
    @Column(nullable=false) private boolean active = true;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected PlatformModule() {}
    public PlatformModule(String code, String name, String description){ this.code=code; this.name=name; this.description=description; }
    @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
    public UUID getId(){return id;} public String getCode(){return code;} public void setCode(String code){this.code=code;} public String getName(){return name;} public void setName(String name){this.name=name;}
    public String getDescription(){return description;} public void setDescription(String description){this.description=description;} public boolean isActive(){return active;} public void setActive(boolean active){this.active=active;} public Instant getCreatedAt(){return createdAt;}
}
