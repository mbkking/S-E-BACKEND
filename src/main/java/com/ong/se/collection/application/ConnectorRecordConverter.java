// Conversion d'une soumission Kobo / ODK en reponses d'un formulaire M4 - B43.
package com.ong.se.collection.application;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.ong.se.collection.application.ConnectorSource.SourceRecord;

import tools.jackson.databind.ObjectMapper;

/**
 * Meme logique que l'import de fichier du front ({@code collection-import.ts}) :
 * <ul>
 * <li>correspondance explicite ({@code questionId -> chemin source}, et {@code meta:date},
 * {@code meta:respondent}, {@code meta:latitude}, {@code meta:longitude}), sinon automatique :
 * meme identifiant que la question, avec ou sans prefixe de groupe ;</li>
 * <li>valeurs converties selon le type de question (nombre, oui/non, date, GPS, choix) ;</li>
 * <li>photos et fichiers ignores : ils se completent dans l'application.</li>
 * </ul>
 */
@Component
public class ConnectorRecordConverter {

	private static final Set<String> UNSUPPORTED = Set.of("PHOTO", "FILE");

	private final ObjectMapper objectMapper;

	public ConnectorRecordConverter(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	/** Reponses et metadonnees pretes pour une collecte. */
	public record Converted(String payloadJson, BigDecimal latitude, BigDecimal longitude, LocalDate collectionDate,
			String respondentRef) {
	}

	/** Une question du formulaire BINOV, reduite a ce qui sert a la conversion. */
	public record Question(String id, String label, String type, List<String> options) {
	}

	@SuppressWarnings("unchecked")
	public List<Question> questions(String schemaJson) {
		List<Question> questions = new ArrayList<>();
		try {
			Map<String, Object> schema = objectMapper.readValue(schemaJson, Map.class);
			if (!(schema.get("questions") instanceof List<?> list)) return questions;
			for (Object item : list) {
				if (!(item instanceof Map<?, ?> map) || map.get("questionId") == null) continue;
				questions.add(new Question(String.valueOf(map.get("questionId")),
						map.get("label") == null ? "" : String.valueOf(map.get("label")),
						FormService.normalizeType(String.valueOf(map.get("type"))),
						options(map.get("optionsJson"))));
			}
		} catch (RuntimeException e) {
			// Schema illisible : aucune question, la collecte sera refusee par le validateur.
		}
		return questions;
	}

	public Converted convert(SourceRecord record, List<Question> questions, Map<String, String> mapping) {
		Map<String, Object> fields = record.fields();
		List<Map<String, Object>> answers = new ArrayList<>();

		for (Question question : questions) {
			if (UNSUPPORTED.contains(question.type())) continue;
			Object raw = fields.get(pathFor(question, mapping, fields));
			if (isEmpty(raw)) continue;
			Object value = toAnswer(question, raw);
			if (value != null) answers.add(Map.of("questionId", question.id(), "value", value));
		}

		BigDecimal[] point = point(fields, mapping, questions);
		String dateRaw = text(fields.get(mapping.getOrDefault("meta:date", "")));
		if (dateRaw == null) dateRaw = firstText(fields, "today", "date", "start", "_submission_time");
		if (dateRaw == null) dateRaw = record.submittedAt();

		String payload;
		try {
			payload = objectMapper.writeValueAsString(Map.of("answers", answers));
		} catch (RuntimeException e) {
			payload = "{\"answers\":[]}";
		}
		return new Converted(payload, point[0], point[1], isoDate(dateRaw),
				text(fields.get(mapping.getOrDefault("meta:respondent", ""))));
	}

	// -------------------------------------------------------------------------
	// Correspondance
	// -------------------------------------------------------------------------

	private static String pathFor(Question question, Map<String, String> mapping, Map<String, Object> fields) {
		String explicit = mapping.get(question.id());
		if (explicit != null && !explicit.isBlank()) return explicit;

		String wanted = key(question.id());
		for (String path : fields.keySet()) {
			String last = path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
			if (key(path).equals(wanted) || key(last).equals(wanted)) return path;
		}
		return "";
	}

	/** Latitude et longitude : correspondance explicite, sinon question GPS, sinon _geolocation (Kobo). */
	private BigDecimal[] point(Map<String, Object> fields, Map<String, String> mapping, List<Question> questions) {
		BigDecimal lat = number(fields.get(mapping.getOrDefault("meta:latitude", "")));
		BigDecimal lng = number(fields.get(mapping.getOrDefault("meta:longitude", "")));
		if (lat != null && lng != null) return new BigDecimal[] { lat, lng };

		for (Question question : questions) {
			if (!"GPS".equals(question.type())) continue;
			Object gps = toGps(fields.get(pathFor(question, mapping, fields)));
			if (gps instanceof Map<?, ?> map) {
				return new BigDecimal[] { number(map.get("latitude")), number(map.get("longitude")) };
			}
		}
		if (fields.get("_geolocation") instanceof List<?> list && list.size() >= 2) {
			return new BigDecimal[] { number(list.get(0)), number(list.get(1)) };
		}
		return new BigDecimal[] { null, null };
	}

	// -------------------------------------------------------------------------
	// Valeurs
	// -------------------------------------------------------------------------

	private Object toAnswer(Question question, Object raw) {
		return switch (question.type()) {
			case "NUMBER" -> {
				BigDecimal number = number(raw);
				yield number == null ? text(raw) : number;
			}
			case "BOOLEAN" -> raw instanceof Boolean b ? b
					: text(raw).toLowerCase(Locale.ROOT).matches("oui|o|yes|y|true|vrai|1");
			case "DATE" -> {
				LocalDate date = isoDate(text(raw));
				yield date == null ? text(raw) : date.toString();
			}
			case "GPS" -> toGps(raw);
			case "CHOICE" -> option(question, text(raw));
			case "MULTI_CHOICE" -> choices(question, raw);
			default -> raw instanceof String s ? s : text(raw);
		};
	}

	/** Kobo : "lat lng alt precision" ; ODK : GeoJSON {"type":"Point","coordinates":[lng, lat, alt]}. */
	private static Object toGps(Object raw) {
		if (raw instanceof Map<?, ?> map && map.get("coordinates") instanceof List<?> coordinates
				&& coordinates.size() >= 2) {
			return gps(number(coordinates.get(1)), number(coordinates.get(0)));
		}
		String value = text(raw);
		if (value == null) return null;
		String[] parts = value.trim().split("[\\s,;]+");
		if (parts.length < 2) return null;
		return gps(number(parts[0]), number(parts[1]));
	}

	private static Object gps(BigDecimal latitude, BigDecimal longitude) {
		if (latitude == null || longitude == null) return null;
		Map<String, Object> point = new LinkedHashMap<>();
		point.put("latitude", latitude);
		point.put("longitude", longitude);
		return point;
	}

	private static List<String> choices(Question question, Object raw) {
		List<String> parts = new ArrayList<>();
		if (raw instanceof List<?> list) {
			list.forEach(item -> parts.add(text(item)));
		} else {
			String value = text(raw);
			boolean spacedOptions = question.options().stream().anyMatch(option -> option.contains(" "));
			String separator = value.matches(".*[|;].*") ? "[|;]" : spacedOptions ? null : "\\s+";
			for (String part : separator == null ? new String[] { value } : value.split(separator)) {
				if (!part.isBlank()) parts.add(part.trim());
			}
		}
		return parts.stream().map(part -> option(question, part)).toList();
	}

	/** L'option du formulaire : a l'identique, sinon sans accents ni casse ; a defaut la valeur brute. */
	private static String option(Question question, String raw) {
		for (String option : question.options()) {
			if (option.equals(raw)) return option;
		}
		for (String option : question.options()) {
			if (key(option).equals(key(raw))) return option;
		}
		return raw;
	}

	@SuppressWarnings("unchecked")
	private List<String> options(Object optionsJson) {
		Object parsed = optionsJson;
		try {
			if (optionsJson instanceof String s) parsed = s.isBlank() ? null : objectMapper.readValue(s, Object.class);
		} catch (RuntimeException e) {
			return List.of();
		}
		if (parsed instanceof Map<?, ?> map) parsed = map.get("options");
		if (!(parsed instanceof List<?> list)) return List.of();

		List<String> values = new ArrayList<>();
		for (Object item : list) {
			if (item instanceof Map<?, ?> map) {
				Object value = map.containsKey("value") ? map.get("value") : map.get("code");
				if (value != null) values.add(String.valueOf(value));
			} else if (item != null) {
				values.add(String.valueOf(item));
			}
		}
		return values;
	}

	// -------------------------------------------------------------------------
	// Outils
	// -------------------------------------------------------------------------

	private static boolean isEmpty(Object raw) {
		if (raw == null) return true;
		String value = raw instanceof String s ? s.trim() : null;
		return value != null && (value.isEmpty() || value.equalsIgnoreCase("n/a"));
	}

	private static String text(Object raw) {
		if (raw == null) return null;
		String value = String.valueOf(raw).trim();
		return value.isEmpty() ? null : value;
	}

	private static String firstText(Map<String, Object> fields, String... keys) {
		for (String key : keys) {
			String value = text(fields.get(key));
			if (value != null) return value;
		}
		return null;
	}

	private static BigDecimal number(Object raw) {
		if (raw instanceof Number n) return new BigDecimal(n.toString());
		String value = text(raw);
		if (value == null) return null;
		try {
			return new BigDecimal(value.replace(" ", "").replace(',', '.'));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** Date ISO, date et heure ISO (Kobo, ODK) ou JJ/MM/AAAA. */
	private static LocalDate isoDate(String raw) {
		if (raw == null) return null;
		try {
			if (raw.matches("^\\d{4}-\\d{2}-\\d{2}.*")) return LocalDate.parse(raw.substring(0, 10));
			String[] parts = raw.split("[/.-]");
			if (parts.length >= 3 && parts[2].length() >= 4) {
				return LocalDate.of(Integer.parseInt(parts[2].substring(0, 4)), Integer.parseInt(parts[1]),
						Integer.parseInt(parts[0]));
			}
		} catch (RuntimeException e) {
			// Date illisible : la collecte garde sa date par defaut.
		}
		return null;
	}

	/** Cle de comparaison : sans accents, sans casse, sans ponctuation. */
	private static String key(String value) {
		if (value == null) return "";
		return Normalizer.normalize(value, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "");
	}
}
