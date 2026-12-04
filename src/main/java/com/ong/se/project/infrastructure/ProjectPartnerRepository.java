// Repository JPA ProjectPartner.
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectPartner;
public interface ProjectPartnerRepository extends JpaRepository<ProjectPartner, UUID> {
 List<ProjectPartner> findByProjectIdAndActiveTrue(UUID projectId);
 Optional<ProjectPartner> findByProjectIdAndPartnerId(UUID projectId, UUID partnerId);
}
