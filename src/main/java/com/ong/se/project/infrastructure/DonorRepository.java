// Repository JPA Donor du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.Donor;
public interface DonorRepository extends JpaRepository<Donor, UUID> {
 Optional<Donor> findByOrganizationIdAndCode(UUID organizationId, String code);
}
