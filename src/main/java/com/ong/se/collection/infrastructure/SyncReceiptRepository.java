// Repository JPA SyncReceipt du module M4.
package com.ong.se.collection.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.collection.domain.SyncReceiptEntity;
public interface SyncReceiptRepository extends JpaRepository<SyncReceiptEntity, UUID> {
 Optional<SyncReceiptEntity> findByClientUuid(UUID clientUuid);
 List<SyncReceiptEntity> findByDeviceIdOrderByCreatedAtDesc(UUID deviceId);
}
