// Validation serveur des reponses de collecte (BF-M4-06).
package com.ong.se.collection.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import org.springframework.stereotype.Component;

import com.ong.se.common.error.FieldErrorItem;
import com.ong.se.common.error.ValidationException;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Rejoue cote serveur les controles du formulaire : structure des reponses,
 * types de questions, champs obligatoires et conditions d'affichage.
 * Les brouillons sont valides sans exiger les champs obligatoires ; la
 * soumission et la synchronisation exigent un payload complet.
 */
@Component
public class SubmissionValidator {

    private final ObjectMapper objectMapper;

    public SubmissionValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void validate(String schemaJson, String payloadJson, boolean enforceRequired) {
        List<FieldErrorItem> errors = new ArrayList<>();
        Map<String, Object> schema = parseObject("draftSchemaJson", schemaJson, errors);
        Map<String, Object> payload = parseObject("payloadJson", payloadJson, errors);
        if (!errors.isEmpty()) throw new ValidationException(errors);

        Map<String, Map<String, Object>> questions = questions(schema);
        Map<String, Object> answers = extractAnswers(payload, questions, enforceRequired, errors);
        if (!errors.isEmpty()) throw new ValidationException(errors);

        for (Map.Entry<String, Map<String, Object>> entry : questions.entrySet()) {
            String questionId = entry.getKey();
            Map<String, Object> question = entry.getValue();
            boolean visible = isVisible(question, answers);
            boolean present = answers.containsKey(questionId) && !isBlankValue(answers.get(questionId));
            boolean required = Boolean.TRUE.equals(question.get("required"));
            if (visible && required && enforceRequired && !present) {
                errors.add(new FieldErrorItem("payloadJson." + questionId, "REQUIRED", "Réponse obligatoire manquante: " + questionId));
            }
            if (present && visible) {
                validateValue(questionId, question, answers.get(questionId), errors);
            }
        }
        if (!errors.isEmpty()) throw new ValidationException(errors);
    }

    private Map<String, Object> extractAnswers(Map<String, Object> payload, Map<String, Map<String, Object>> questions,
                                               boolean enforceRequired, List<FieldErrorItem> errors) {
        Map<String, Object> answers = new LinkedHashMap<>();
        Object rawAnswers = payload.get("answers");
        if (rawAnswers instanceof List<?> list) {
            for (Object item : list) {
                if (!(item instanceof Map<?, ?> answer)) {
                    errors.add(new FieldErrorItem("payloadJson.answers", "INVALID", "Chaque réponse doit être un objet."));
                    continue;
                }
                Object id = answer.containsKey("questionId") ? answer.get("questionId") : answer.get("id");
                if (id == null || String.valueOf(id).isBlank()) {
                    errors.add(new FieldErrorItem("payloadJson.answers", "REQUIRED", "questionId requis dans une réponse."));
                    continue;
                }
                String questionId = String.valueOf(id);
                if (!questions.containsKey(questionId)) {
                    errors.add(new FieldErrorItem("payloadJson." + questionId, "UNKNOWN_QUESTION", "Question inconnue dans le formulaire."));
                    continue;
                }
                if (answers.containsKey(questionId)) {
                    errors.add(new FieldErrorItem("payloadJson." + questionId, "DUPLICATE", "Réponse dupliquée."));
                    continue;
                }
                answers.put(questionId, answer.containsKey("value") ? answer.get("value") : answer.get("answer"));
            }
            return answers;
        }
        if (rawAnswers != null) {
            errors.add(new FieldErrorItem("payloadJson.answers", "INVALID", "answers doit être une liste."));
            return answers;
        }
        // Tolerance pour les clients historiques : objet {questionId: value}.
        for (Map.Entry<String, Object> entry : payload.entrySet()) {
            if (questions.containsKey(entry.getKey())) answers.put(entry.getKey(), entry.getValue());
        }
        if (answers.isEmpty() && enforceRequired && questions.values().stream().anyMatch(q -> Boolean.TRUE.equals(q.get("required")))) {
            errors.add(new FieldErrorItem("payloadJson.answers", "REQUIRED", "Aucune réponse fournie."));
        }
        return answers;
    }

    private void validateValue(String questionId, Map<String, Object> question, Object value, List<FieldErrorItem> errors) {
        String type = FormService.normalizeType(String.valueOf(question.get("type")));
        String field = "payloadJson." + questionId;
        switch (type) {
            case "TEXT" -> {
                if (!(value instanceof String)) error(errors, field, "une chaîne de caractères est attendue");
            }
            case "NUMBER" -> {
                if (value instanceof Boolean || !isNumber(value)) error(errors, field, "un nombre est attendu");
            }
            case "DATE" -> {
                if (!(value instanceof String) || !isDate((String) value)) error(errors, field, "une date ISO-8601 est attendue");
            }
            case "BOOLEAN" -> {
                if (!(value instanceof Boolean)) error(errors, field, "un booléen est attendu");
            }
            case "CHOICE" -> {
                List<Object> options = options(question.get("optionsJson"));
                if (value instanceof Collection<?> || value instanceof Map<?, ?>) {
                    error(errors, field, "une valeur unique est attendue");
                } else if (!options.isEmpty() && !containsOption(options, value)) {
                    error(errors, field, "valeur absente des options autorisées");
                }
            }
            case "MULTI_CHOICE" -> {
                if (!(value instanceof Collection<?> values)) {
                    error(errors, field, "une liste de valeurs est attendue");
                } else {
                    List<Object> options = options(question.get("optionsJson"));
                    for (Object v : values) {
                        if (!options.isEmpty() && !containsOption(options, v)) {
                            error(errors, field, "valeur absente des options autorisées: " + v);
                            break;
                        }
                    }
                }
            }
            case "GPS" -> validateGps(field, value, errors);
            case "PHOTO", "FILE" -> {
                if (value instanceof String s) {
                    if (s.isBlank()) error(errors, field, "référence de fichier requise");
                } else if (value instanceof Map<?, ?> map) {
                    if (map.get("attachmentId") == null && map.get("id") == null && map.get("url") == null) {
                        error(errors, field, "attachmentId, id ou url requis");
                    }
                } else {
                    error(errors, field, "référence de fichier attendue");
                }
            }
            default -> { /* type libre : aucune contrainte supplementaire */ }
        }
    }

    private void validateGps(String field, Object value, List<FieldErrorItem> errors) {
        BigDecimal lat = null, lng = null;
        if (value instanceof Map<?, ?> map) {
            lat = decimal(map.get("latitude") != null ? map.get("latitude") : map.get("lat"));
            lng = decimal(map.get("longitude") != null ? map.get("longitude") : (map.get("lng") != null ? map.get("lng") : map.get("lon")));
        } else if (value instanceof String s && s.contains(",")) {
            String[] parts = s.split(",", 2);
            lat = decimal(parts[0]);
            lng = decimal(parts[1]);
        }
        if (lat == null || lng == null) { error(errors, field, "coordonnées GPS {latitude,longitude} attendues"); return; }
        if (lat.compareTo(BigDecimal.valueOf(-90)) < 0 || lat.compareTo(BigDecimal.valueOf(90)) > 0)
            error(errors, field, "latitude hors bornes [-90,90]");
        if (lng.compareTo(BigDecimal.valueOf(-180)) < 0 || lng.compareTo(BigDecimal.valueOf(180)) > 0)
            error(errors, field, "longitude hors bornes [-180,180]");
    }

    private boolean isVisible(Map<String, Object> question, Map<String, Object> answers) {
        Object rules = question.get("rulesJson");
        if (rules == null || String.valueOf(rules).isBlank()) return true;
        Map<String, Object> parsed;
        try { parsed = objectMapper.readValue(String.valueOf(rules), new TypeReference<Map<String, Object>>() {}); }
        catch (Exception e) { return true; }
        Object condition = parsed.get("showIf") != null ? parsed.get("showIf") : parsed.get("visibleIf");
        if (!(condition instanceof Map<?, ?> cond) || cond.get("questionId") == null) return true;
        Object actual = answers.get(String.valueOf(cond.get("questionId")));
        if (cond.containsKey("equals")) return valuesEqual(actual, cond.get("equals"));
        if (cond.containsKey("notEquals")) return !valuesEqual(actual, cond.get("notEquals"));
        if (cond.containsKey("in") && cond.get("in") instanceof Collection<?> allowed) {
            return allowed.stream().anyMatch(v -> valuesEqual(actual, v));
        }
        return true;
    }

    private static boolean valuesEqual(Object a, Object b) {
        if (a instanceof Number na && b instanceof Number nb) return new BigDecimal(na.toString()).compareTo(new BigDecimal(nb.toString())) == 0;
        return Objects.equals(a == null ? null : String.valueOf(a), b == null ? null : String.valueOf(b));
    }

    private static boolean containsOption(List<Object> options, Object value) {
        return options.stream().anyMatch(o -> valuesEqual(o, value));
    }

    private static boolean isBlankValue(Object value) {
        if (value == null) return true;
        if (value instanceof String s) return s.isBlank();
        if (value instanceof Collection<?> c) return c.isEmpty();
        if (value instanceof Map<?, ?> m) return m.isEmpty();
        return false;
    }

    private static boolean isNumber(Object value) {
        if (value instanceof Number) return true;
        if (!(value instanceof String s)) return false;
        try { new BigDecimal(s.trim()); return true; } catch (Exception e) { return false; }
    }

    private static boolean isDate(String value) {
        try { LocalDate.parse(value); return true; } catch (Exception ignored) { }
        try { Instant.parse(value); return true; } catch (Exception ignored) { }
        try { java.time.LocalDateTime.parse(value); return true; } catch (Exception ignored) { }
        return false;
    }

    private static BigDecimal decimal(Object value) {
        if (value == null) return null;
        try { return new BigDecimal(String.valueOf(value)); } catch (Exception e) { return null; }
    }

    private static void error(List<FieldErrorItem> errors, String field, String message) {
        errors.add(new FieldErrorItem(field, "INVALID", message));
    }

    private Map<String, Object> parseObject(String field, String json, List<FieldErrorItem> errors) {
        if (json == null || json.isBlank()) return new LinkedHashMap<>();
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            return parsed == null ? new LinkedHashMap<>() : parsed;
        } catch (Exception e) {
            errors.add(new FieldErrorItem(field, "INVALID", "JSON invalide."));
            return new LinkedHashMap<>();
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Map<String, Object>> questions(Map<String, Object> schema) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        Object raw = schema.get("questions");
        if (!(raw instanceof List<?> list)) return result;
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                Object id = map.get("questionId");
                if (id != null) result.put(String.valueOf(id), (Map<String, Object>) map);
            }
        }
        return result;
    }

    private List<Object> options(Object optionsJson) {
        if (optionsJson == null) return List.of();
        Object parsed = optionsJson;
        if (optionsJson instanceof String s) {
            if (s.isBlank()) return List.of();
            try { parsed = objectMapper.readValue(s, Object.class); } catch (Exception e) { return List.of(); }
        }
        if (parsed instanceof Map<?, ?> m) parsed = m.get("options");
        if (!(parsed instanceof List<?> list)) return List.of();
        List<Object> values = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                Object v = map.containsKey("value") ? map.get("value") : map.get("code");
                if (v != null) values.add(v);
            } else if (item != null) {
                values.add(item);
            }
        }
        return values;
    }
}
