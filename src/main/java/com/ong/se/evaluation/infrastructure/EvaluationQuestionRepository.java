// Repository JPA EvaluationQuestion du module M7.
package com.ong.se.evaluation.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.evaluation.domain.EvaluationQuestion;
public interface EvaluationQuestionRepository extends JpaRepository<EvaluationQuestion, UUID> { List<EvaluationQuestion> findByEvaluationId(UUID evaluationId); }
