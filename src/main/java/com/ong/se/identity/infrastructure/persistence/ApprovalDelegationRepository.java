// Repository JPA des delegations d approbation (A2.6 MVP).
package com.ong.se.identity.infrastructure.persistence;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.identity.domain.ApprovalDelegation;
public interface ApprovalDelegationRepository extends JpaRepository<ApprovalDelegation, UUID> {
    List<ApprovalDelegation> findByDelegatorIdOrderByCreatedAtDesc(UUID delegatorId);
    List<ApprovalDelegation> findByDelegateIdOrderByCreatedAtDesc(UUID delegateId);
}
