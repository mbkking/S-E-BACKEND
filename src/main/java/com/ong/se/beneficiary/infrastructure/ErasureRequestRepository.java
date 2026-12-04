// Repository JPA des demandes d effacement/anonymisation (A1.7 MVP).
package com.ong.se.beneficiary.infrastructure;
import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.beneficiary.domain.ErasureRequest;
public interface ErasureRequestRepository extends JpaRepository<ErasureRequest, UUID> {}
