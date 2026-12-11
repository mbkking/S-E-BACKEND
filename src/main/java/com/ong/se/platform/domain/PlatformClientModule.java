package com.ong.se.platform.domain;
import java.io.Serializable; import java.time.Instant; import java.util.UUID; import jakarta.persistence.*;
@Entity @Table(name="platform_client_modules")
@IdClass(PlatformClientModule.Pk.class)
public class PlatformClientModule {
    @Id @Column(name="client_id") private UUID clientId;
    @Id @Column(name="module_id") private UUID moduleId;
    @Column(nullable=false) private boolean enabled = true;
    @Column(name="enabled_at", nullable=false) private Instant enabledAt;
    protected PlatformClientModule() {}
    public PlatformClientModule(UUID clientId, UUID moduleId, boolean enabled){ this.clientId=clientId; this.moduleId=moduleId; this.enabled=enabled; }
    @PrePersist void prePersist(){ if(enabledAt==null) enabledAt=Instant.now(); }
    public UUID getClientId(){return clientId;} public UUID getModuleId(){return moduleId;} public boolean isEnabled(){return enabled;} public void setEnabled(boolean enabled){this.enabled=enabled;} public Instant getEnabledAt(){return enabledAt;}
    public static class Pk implements Serializable { public UUID clientId; public UUID moduleId; public Pk(){} public Pk(UUID clientId, UUID moduleId){this.clientId=clientId; this.moduleId=moduleId;}
        @Override public boolean equals(Object o){ if(this==o) return true; if(!(o instanceof Pk p)) return false; return java.util.Objects.equals(clientId,p.clientId)&&java.util.Objects.equals(moduleId,p.moduleId);} 
        @Override public int hashCode(){ return java.util.Objects.hash(clientId,moduleId);} }
}
