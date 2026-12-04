// Repository JPA NotificationPreference du module M11.
package com.ong.se.transversal.infrastructure;
import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.transversal.domain.NotificationPreference;
public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, UUID> {
    Optional<NotificationPreference> findByUserId(UUID userId);
}
