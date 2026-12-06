// DTO EvaluationReportView du module M7 : rapport complet (detail et export).
package com.ong.se.evaluation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record EvaluationReportView(
        Instant generatedAt,
        EvaluationView evaluation,
        BigDecimal weightedScore,
        List<CriterionView> criteria,
        List<QuestionView> questions,
        List<MethodView> methods,
        List<FindingView> findings,
        List<EvidenceView> evidence,
        List<EvaluationEvaluatorView> evaluators,
        List<RecommendationView> recommendations,
        List<EvaluationHistoryView> history,
        List<EvaluationReportVersionView> reportVersions) {
}
