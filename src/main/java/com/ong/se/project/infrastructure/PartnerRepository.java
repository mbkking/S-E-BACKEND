// Repository JPA Partner.
package com.ong.se.project.infrastructure;
import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.Partner;
public interface PartnerRepository extends JpaRepository<Partner, UUID> {}
