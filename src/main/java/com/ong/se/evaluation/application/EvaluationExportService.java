// Service d'export M7 : JSON, CSV, PDF et Word (DOCX) reels.
package com.ong.se.evaluation.application;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.evaluation.api.dto.CriterionView;
import com.ong.se.evaluation.api.dto.EvaluationEvaluatorView;
import com.ong.se.evaluation.api.dto.EvaluationHistoryView;
import com.ong.se.evaluation.api.dto.EvaluationReportVersionView;
import com.ong.se.evaluation.api.dto.EvaluationReportView;
import com.ong.se.evaluation.api.dto.EvidenceView;
import com.ong.se.evaluation.api.dto.FindingView;
import com.ong.se.evaluation.api.dto.MethodView;
import com.ong.se.evaluation.api.dto.QuestionView;
import com.ong.se.evaluation.api.dto.RecommendationView;

import tools.jackson.databind.ObjectMapper;

@Service
public class EvaluationExportService {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(java.time.ZoneId.systemDefault());

    private final EvaluationService evaluationService;
    private final ObjectMapper objectMapper;

    public EvaluationExportService(EvaluationService evaluationService, ObjectMapper objectMapper) {
        this.evaluationService = evaluationService;
        this.objectMapper = objectMapper;
    }

    public ExportResult export(AuthenticatedUser actor, UUID evaluationId, String format) {
        String normalized = normalize(format);
        EvaluationReportView report = evaluationService.buildReport(actor, evaluationId);
        return switch (normalized) {
            case "json" -> new ExportResult(toJson(report), MediaType.APPLICATION_JSON, fileName(evaluationId, "json"));
            case "csv" -> new ExportResult(toCsv(report), MediaType.parseMediaType("text/csv;charset=UTF-8"),
                    fileName(evaluationId, "csv"));
            case "pdf" -> new ExportResult(toPdf(report), MediaType.APPLICATION_PDF,
                    fileName(evaluationId, "pdf"));
            case "docx" -> new ExportResult(toDocx(report),
                    MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
                    fileName(evaluationId, "docx"));
            default -> throw new ApiException(ErrorCode.BAD_REQUEST,
                    "Format export non supporte (json, csv, pdf, docx).");
        };
    }

    private static String normalize(String format) {
        String normalized = format == null ? "json" : format.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "word", "doc" -> "docx";
            default -> normalized;
        };
    }

    private static String fileName(UUID evaluationId, String extension) {
        return "evaluation-" + evaluationId + "." + extension;
    }

    private byte[] toJson(EvaluationReportView report) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(report);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Erreur de generation du JSON.");
        }
    }

    private byte[] toCsv(EvaluationReportView report) {
        CsvBuilder csv = new CsvBuilder();
        csv.row("Rapport d'evaluation");
        csv.row("Champ", "Valeur");
        var evaluation = report.evaluation();
        csv.row("Identifiant", text(evaluation.id()));
        csv.row("Titre", text(evaluation.title()));
        csv.row("Type", text(evaluation.type()));
        csv.row("Statut", text(evaluation.status()));
        csv.row("Projet", text(evaluation.projectId()));
        csv.row("Objectif", text(evaluation.objective()));
        csv.row("Methodologie", text(evaluation.methodology()));
        csv.row("Perimetre", text(evaluation.scope()));
        csv.row("Periode planifiee", period(evaluation.plannedStart(), evaluation.plannedEnd()));
        csv.row("Periode reelle", period(evaluation.actualStart(), evaluation.actualEnd()));
        csv.row("Evaluateur principal", text(evaluation.leadEvaluatorId()));
        csv.row("Score pondere", decimal(report.weightedScore()));
        csv.row("Version", String.valueOf(evaluation.versionNumber()));
        csv.row("Publie le", date(evaluation.publishedAt()));
        csv.row("Genere le", date(report.generatedAt()));

        csv.blank();
        csv.row("Criteres");
        csv.row("ID", "Critere", "Note", "Valeur", "Poids", "Source de verification", "Analyse", "Justification");
        for (CriterionView criterion : report.criteria()) {
            csv.row(text(criterion.id()), text(criterion.criterion()), text(criterion.rating()),
                    decimal(criterion.ratingValue()), decimal(criterion.weight()),
                    text(criterion.verificationSource()), text(criterion.analysis()),
                    text(criterion.justification()));
        }

        csv.blank();
        csv.row("Questions");
        csv.row("ID", "Question", "Type de reponse", "Reponse", "Valeur", "Justification", "Repondue");
        for (QuestionView question : report.questions()) {
            csv.row(text(question.id()), text(question.questionText()), text(question.responseType()),
                    response(question), decimal(question.responseValue()), text(question.responseJustification()),
                    question.answered() ? "OUI" : "NON");
        }

        csv.blank();
        csv.row("Methodes");
        csv.row("ID", "Methode", "Echantillonnage", "Description", "Source de verification");
        for (MethodView method : report.methods()) {
            csv.row(text(method.id()), text(method.method()), text(method.sampling()),
                    text(method.description()), text(method.verificationSource()));
        }

        csv.blank();
        csv.row("Constats");
        csv.row("ID", "Critere", "Constat", "Description", "Analyse", "Source", "Importance", "Recommandation");
        for (FindingView finding : report.findings()) {
            csv.row(text(finding.id()), text(finding.criterion()), text(finding.findingText()),
                    text(finding.description()), text(finding.analysis()), text(finding.source()),
                    text(finding.importance()), text(finding.recommendationId()));
        }

        csv.blank();
        csv.row("Preuves");
        csv.row("ID", "Constat", "Document", "Reference", "Source", "Titre", "Note");
        for (EvidenceView evidence : report.evidence()) {
            csv.row(text(evidence.id()), text(evidence.findingId()), text(evidence.documentId()),
                    text(evidence.reference()), text(evidence.source()), text(evidence.title()), text(evidence.note()));
        }

        csv.blank();
        csv.row("Equipe d'evaluation");
        csv.row("ID", "Utilisateur", "Role", "Ajoute par", "Ajoute le");
        for (EvaluationEvaluatorView evaluator : report.evaluators()) {
            csv.row(text(evaluator.id()), text(evaluator.userId()), text(evaluator.role()),
                    text(evaluator.addedBy()), date(evaluator.addedAt()));
        }

        csv.blank();
        csv.row("Recommandations");
        csv.row("ID", "Titre", "Critere", "Priorite", "Responsable", "Echeance", "Statut", "Avancement",
                "Action proposee", "Mise en oeuvre", "Verification", "Cloture", "En retard");
        for (RecommendationView recommendation : report.recommendations()) {
            csv.row(text(recommendation.id()), text(recommendation.title()), text(recommendation.criterion()),
                    text(recommendation.priority()), text(recommendation.ownerId()), text(recommendation.dueDate()),
                    text(recommendation.status()), recommendation.progressPercent() + " %",
                    text(recommendation.proposedAction()), text(recommendation.implementationNote()),
                    text(recommendation.verificationComment()), text(recommendation.closureComment()),
                    recommendation.overdue() ? "OUI" : "NON");
        }

        csv.blank();
        csv.row("Historique");
        csv.row("ID", "Action", "De", "Vers", "Commentaire", "Acteur", "Date");
        for (EvaluationHistoryView history : report.history()) {
            csv.row(text(history.id()), text(history.action()), text(history.fromStatus()),
                    text(history.toStatus()), text(history.comment()), text(history.actorId()),
                    date(history.occurredAt()));
        }

        csv.blank();
        csv.row("Versions du rapport");
        csv.row("ID", "Version", "Publie par", "Publie le", "Document", "Commentaire");
        for (EvaluationReportVersionView version : report.reportVersions()) {
            csv.row(text(version.id()), String.valueOf(version.versionNumber()), text(version.publishedBy()),
                    date(version.publishedAt()), text(version.documentId()), text(version.comment()));
        }
        return csv.build().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] toPdf(EvaluationReportView report) {
        SimplePdfWriter pdf = new SimplePdfWriter();
        for (ExportLine line : buildLines(report)) {
            switch (line.style()) {
                case TITLE -> pdf.title(line.text());
                case HEADING -> pdf.heading(line.text());
                default -> pdf.line(line.text());
            }
        }
        return pdf.build();
    }

    private byte[] toDocx(EvaluationReportView report) {
        try (XWPFDocument document = new XWPFDocument();
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (ExportLine line : buildLines(report)) {
                XWPFParagraph paragraph = document.createParagraph();
                paragraph.setSpacingAfter(0);
                XWPFRun run = paragraph.createRun();
                switch (line.style()) {
                    case TITLE -> {
                        run.setBold(true);
                        run.setFontSize(18);
                        paragraph.setSpacingAfter(180);
                    }
                    case HEADING -> {
                        run.setBold(true);
                        run.setFontSize(13);
                        paragraph.setSpacingBefore(180);
                    }
                    default -> run.setFontSize(10);
                }
                run.setText(line.text());
            }
            document.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Erreur de generation du document Word.");
        }
    }

    private List<ExportLine> buildLines(EvaluationReportView report) {
        List<ExportLine> lines = new ArrayList<>();
        var evaluation = report.evaluation();
        lines.add(new ExportLine("Rapport d'evaluation : " + text(evaluation.title()), ExportStyle.TITLE));
        lines.add(new ExportLine("Identifiant : " + text(evaluation.id()), ExportStyle.NORMAL));
        lines.add(new ExportLine("Type : " + text(evaluation.type()) + " | Statut : " + text(evaluation.status()),
                ExportStyle.NORMAL));
        lines.add(new ExportLine("Projet : " + text(evaluation.projectId()), ExportStyle.NORMAL));
        lines.add(new ExportLine("Periode planifiee : " + period(evaluation.plannedStart(), evaluation.plannedEnd()),
                ExportStyle.NORMAL));
        lines.add(new ExportLine("Periode reelle : " + period(evaluation.actualStart(), evaluation.actualEnd()),
                ExportStyle.NORMAL));
        lines.add(new ExportLine("Evaluateur principal : " + text(evaluation.leadEvaluatorId()), ExportStyle.NORMAL));
        lines.add(new ExportLine("Version : " + evaluation.versionNumber() + " | Publie le : "
                + date(evaluation.publishedAt()), ExportStyle.NORMAL));
        lines.add(new ExportLine("Score pondere : " + decimal(report.weightedScore()), ExportStyle.NORMAL));
        lines.add(new ExportLine("Objectif : " + text(evaluation.objective()), ExportStyle.NORMAL));
        lines.add(new ExportLine("Methodologie : " + text(evaluation.methodology()), ExportStyle.NORMAL));
        lines.add(new ExportLine("Perimetre : " + text(evaluation.scope()), ExportStyle.NORMAL));

        lines.add(new ExportLine("Criteres et appreciations", ExportStyle.HEADING));
        if (report.criteria().isEmpty()) {
            lines.add(new ExportLine("Aucun critere.", ExportStyle.NORMAL));
        }
        for (CriterionView criterion : report.criteria()) {
            lines.add(new ExportLine("- " + text(criterion.criterion()) + " | note : " + text(criterion.rating())
                    + " | valeur : " + decimal(criterion.ratingValue()) + "/5 | poids : " + decimal(criterion.weight()),
                    ExportStyle.NORMAL));
            lines.add(new ExportLine("  analyse : " + text(criterion.analysis()), ExportStyle.NORMAL));
            lines.add(new ExportLine("  source de verification : " + text(criterion.verificationSource()),
                    ExportStyle.NORMAL));
            lines.add(new ExportLine("  justification : " + text(criterion.justification()), ExportStyle.NORMAL));
        }

        lines.add(new ExportLine("Questions et reponses", ExportStyle.HEADING));
        if (report.questions().isEmpty()) {
            lines.add(new ExportLine("Aucune question.", ExportStyle.NORMAL));
        }
        for (QuestionView question : report.questions()) {
            lines.add(new ExportLine("- [" + text(question.responseType()) + "] " + text(question.questionText())
                    + " => " + response(question) + (question.answered() ? "" : " (non repondue)"),
                    ExportStyle.NORMAL));
            if (notBlank(question.responseJustification())) {
                lines.add(new ExportLine("  justification : " + question.responseJustification(),
                        ExportStyle.NORMAL));
            }
        }

        lines.add(new ExportLine("Methodes d'evaluation", ExportStyle.HEADING));
        if (report.methods().isEmpty()) {
            lines.add(new ExportLine("Aucune methode.", ExportStyle.NORMAL));
        }
        for (MethodView method : report.methods()) {
            lines.add(new ExportLine("- " + text(method.method()) + " | echantillonnage : "
                    + text(method.sampling()) + " | source : " + text(method.verificationSource()),
                    ExportStyle.NORMAL));
            if (notBlank(method.description())) {
                lines.add(new ExportLine("  " + method.description(), ExportStyle.NORMAL));
            }
        }

        lines.add(new ExportLine("Constats et preuves", ExportStyle.HEADING));
        if (report.findings().isEmpty()) {
            lines.add(new ExportLine("Aucun constat.", ExportStyle.NORMAL));
        }
        for (FindingView finding : report.findings()) {
            lines.add(new ExportLine("- " + text(finding.findingText()) + " | critere : "
                    + text(finding.criterion()) + " | importance : " + text(finding.importance()),
                    ExportStyle.NORMAL));
            lines.add(new ExportLine("  description : " + text(finding.description()), ExportStyle.NORMAL));
            lines.add(new ExportLine("  analyse : " + text(finding.analysis()) + " | source : "
                    + text(finding.source()), ExportStyle.NORMAL));
            lines.add(new ExportLine("  recommandation : " + text(finding.recommendationId()), ExportStyle.NORMAL));
            for (EvidenceView evidence : report.evidence()) {
                if (finding.id() != null && finding.id().equals(evidence.findingId())) {
                    lines.add(new ExportLine("  preuve : " + text(evidence.title()) + " | reference : "
                            + text(evidence.reference()) + " | source : " + text(evidence.source()),
                            ExportStyle.NORMAL));
                }
            }
        }

        lines.add(new ExportLine("Equipe d'evaluation", ExportStyle.HEADING));
        if (report.evaluators().isEmpty()) {
            lines.add(new ExportLine("Aucun evaluateur.", ExportStyle.NORMAL));
        }
        for (EvaluationEvaluatorView evaluator : report.evaluators()) {
            lines.add(new ExportLine("- " + text(evaluator.role()) + " : " + text(evaluator.userId())
                    + " (ajoute le " + date(evaluator.addedAt()) + ")", ExportStyle.NORMAL));
        }

        lines.add(new ExportLine("Recommandations", ExportStyle.HEADING));
        if (report.recommendations().isEmpty()) {
            lines.add(new ExportLine("Aucune recommandation.", ExportStyle.NORMAL));
        }
        for (RecommendationView recommendation : report.recommendations()) {
            lines.add(new ExportLine("- " + text(recommendation.title()) + " | statut : "
                    + text(recommendation.status()) + " | priorite : " + text(recommendation.priority())
                    + " | avancement : " + recommendation.progressPercent() + " %"
                    + (recommendation.overdue() ? " | EN RETARD" : ""), ExportStyle.NORMAL));
            lines.add(new ExportLine("  responsable : " + text(recommendation.ownerId()) + " | echeance : "
                    + text(recommendation.dueDate()), ExportStyle.NORMAL));
            lines.add(new ExportLine("  description : " + text(recommendation.description()), ExportStyle.NORMAL));
            lines.add(new ExportLine("  action proposee : " + text(recommendation.proposedAction()),
                    ExportStyle.NORMAL));
            lines.add(new ExportLine("  mise en oeuvre : " + text(recommendation.implementationNote()),
                    ExportStyle.NORMAL));
            lines.add(new ExportLine("  verification : " + text(recommendation.verificationComment()),
                    ExportStyle.NORMAL));
            lines.add(new ExportLine("  cloture : " + text(recommendation.closureComment()), ExportStyle.NORMAL));
        }

        lines.add(new ExportLine("Historique du workflow", ExportStyle.HEADING));
        if (report.history().isEmpty()) {
            lines.add(new ExportLine("Aucun evenement.", ExportStyle.NORMAL));
        }
        for (EvaluationHistoryView history : report.history()) {
            lines.add(new ExportLine("- " + date(history.occurredAt()) + " | " + text(history.action())
                    + " | " + text(history.fromStatus()) + " -> " + text(history.toStatus())
                    + " | " + text(history.comment()), ExportStyle.NORMAL));
        }

        lines.add(new ExportLine("Versions publiees du rapport", ExportStyle.HEADING));
        if (report.reportVersions().isEmpty()) {
            lines.add(new ExportLine("Aucune version publiee.", ExportStyle.NORMAL));
        }
        for (EvaluationReportVersionView version : report.reportVersions()) {
            lines.add(new ExportLine("- v" + version.versionNumber() + " | " + date(version.publishedAt())
                    + " | document : " + text(version.documentId()) + " | " + text(version.comment()),
                    ExportStyle.NORMAL));
        }
        return lines;
    }

    private static String response(QuestionView question) {
        if (question.responseText() != null && !question.responseText().isBlank()) {
            return question.responseText();
        }
        if (question.responseValue() != null) {
            return decimal(question.responseValue());
        }
        if (question.responseOptions() != null && !question.responseOptions().isEmpty()) {
            return String.join(" / ", question.responseOptions());
        }
        return "";
    }

    private static String period(java.time.LocalDate start, java.time.LocalDate end) {
        return text(start) + " -> " + text(end);
    }

    private static String date(Instant value) {
        return value == null ? "-" : DATE_TIME.format(value);
    }

    private static String decimal(BigDecimal value) {
        return value == null ? "-" : value.stripTrailingZeros().toPlainString();
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static String text(Object value) {
        if (value == null) {
            return "-";
        }
        String text = String.valueOf(value);
        return text.isBlank() ? "-" : text;
    }

    public record ExportResult(byte[] content, MediaType mediaType, String filename) {
    }

    private enum ExportStyle {
        TITLE, HEADING, NORMAL
    }

    private record ExportLine(String text, ExportStyle style) {
    }

    private static final class CsvBuilder {
        private final StringBuilder builder = new StringBuilder("\uFEFF");

        void row(String... values) {
            for (int i = 0; i < values.length; i++) {
                if (i > 0) {
                    builder.append(',');
                }
                builder.append(escape(values[i]));
            }
            builder.append("\r\n");
        }

        void blank() {
            builder.append("\r\n");
        }

        String build() {
            return builder.toString();
        }

        private static String escape(String value) {
            String safe = value == null ? "" : value;
            boolean quote = safe.indexOf(',') >= 0 || safe.indexOf('"') >= 0 || safe.indexOf('\n') >= 0
                    || safe.indexOf('\r') >= 0;
            String escaped = safe.replace("\"", "\"\"");
            return quote ? "\"" + escaped + "\"" : escaped;
        }
    }
}
