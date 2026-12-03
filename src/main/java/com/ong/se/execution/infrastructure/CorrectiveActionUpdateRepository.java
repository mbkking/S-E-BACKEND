// Repository JPA CorrectiveActionUpdate du module M5.
package com.ong.se.execution.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.execution.domain.CorrectiveActionUpdate;
public interface CorrectiveActionUpdateRepository extends JpaRepository<CorrectiveActionUpdate, UUID> {
    List<CorrectiveActionUpdate> findByCorrectiveActionIdOrderByCreatedAtAsc(UUID correctiveActionId);
}
