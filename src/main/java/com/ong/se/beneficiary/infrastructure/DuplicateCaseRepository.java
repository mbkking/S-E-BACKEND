// Repository JPA DuplicateCase du module M8.
package com.ong.se.beneficiary.infrastructure;
import java.util.UUID;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.ong.se.beneficiary.domain.DuplicateCase; import com.ong.se.beneficiary.domain.DuplicateCaseStatus;
public interface DuplicateCaseRepository extends JpaRepository<DuplicateCase, UUID>, JpaSpecificationExecutor<DuplicateCase> { Page<DuplicateCase> findByStatus(DuplicateCaseStatus status, Pageable pageable); }
