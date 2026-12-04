// Repository JPA ReportJob du module M11.
package com.ong.se.transversal.infrastructure;
import java.util.UUID;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.transversal.domain.ReportJob;
public interface ReportJobRepository extends JpaRepository<ReportJob, UUID> {
    Page<ReportJob> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
