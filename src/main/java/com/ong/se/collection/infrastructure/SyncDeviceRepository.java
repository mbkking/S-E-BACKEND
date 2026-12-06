// Repository JPA SyncDevice du module M4.
package com.ong.se.collection.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.collection.domain.SyncDeviceEntity;
public interface SyncDeviceRepository extends JpaRepository<SyncDeviceEntity, UUID> {
 List<SyncDeviceEntity> findByOwnerIdOrderByLastSeenAtDesc(UUID ownerId);
}
