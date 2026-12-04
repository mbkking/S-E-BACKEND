// Repository JPA RecommendationUpdate du module M7.
package com.ong.se.evaluation.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.evaluation.domain.RecommendationUpdate;
public interface RecommendationUpdateRepository extends JpaRepository<RecommendationUpdate, UUID> { List<RecommendationUpdate> findByRecommendationIdOrderByCreatedAtAsc(UUID recommendationId); }
