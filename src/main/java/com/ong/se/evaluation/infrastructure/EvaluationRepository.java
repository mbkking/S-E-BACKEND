// Repository JPA Evaluation du module M7.
package com.ong.se.evaluation.infrastructure;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.ong.se.evaluation.domain.Evaluation;
public interface EvaluationRepository extends JpaRepository<Evaluation, UUID>, JpaSpecificationExecutor<Evaluation> {}
