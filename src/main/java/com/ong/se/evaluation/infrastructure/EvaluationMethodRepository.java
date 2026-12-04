// Repository JPA EvaluationMethod du module M7.
package com.ong.se.evaluation.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.evaluation.domain.EvaluationMethod;
public interface EvaluationMethodRepository extends JpaRepository<EvaluationMethod, UUID> { List<EvaluationMethod> findByEvaluationId(UUID evaluationId); }
