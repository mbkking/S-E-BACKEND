// Source KoboToolbox (API v2) pour les connecteurs de collecte - B43.
package com.ong.se.collection.application;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.ong.se.collection.domain.ConnectorEntity;

import tools.jackson.databind.JsonNode;

/**
 * KoboToolbox, API v2, authentification par jeton ({@code Authorization: Token ...}).
 * <ul>
 * <li>{@code sourceRef} : identifiant de l'asset (formulaire), ex. {@code aBcDeFgHiJ}.</li>
 * <li>Champs : {@code GET /api/v2/assets/{uid}/?format=json}, liste {@code content.survey}.</li>
 * <li>Soumissions : {@code GET /api/v2/assets/{uid}/data/?format=json}, triees et filtrees sur
 * {@code _submission_time}. Kobo exporte deja les groupes en chemins {@code groupe/question}.</li>
 * </ul>
 */
@Component
public class KoboSource implements ConnectorSource {

	private static final int PAGE_SIZE = 500;

	private final ConnectorHttp http;

	public KoboSource(ConnectorHttp http) {
		this.http = http;
	}

	@Override
	public ConnectorEntity.Provider provider() {
		return ConnectorEntity.Provider.KOBO;
	}

	@Override
	public List<SourceField> fields(ConnectorEntity connector, String secret) {
		String url = assetUrl(connector) + "/?format=json";
		JsonNode survey = http.getJson(connector.getServerUrl(), url, auth(secret)).path("content").path("survey");

		List<SourceField> fields = new ArrayList<>();
		for (JsonNode item : survey) {
			String type = item.path("type").asString("");
			if (type.startsWith("begin_") || type.startsWith("end_") || type.isBlank()) continue;
			String path = item.hasNonNull("$xpath") ? item.path("$xpath").asString() : item.path("name").asString("");
			if (path.isBlank()) continue;
			fields.add(new SourceField(path, label(item), type));
		}
		return fields;
	}

	@Override
	public List<SourceRecord> fetchSince(ConnectorEntity connector, String secret, String cursor, int limit) {
		StringBuilder url = new StringBuilder(assetUrl(connector))
				.append("/data/?format=json&limit=").append(PAGE_SIZE)
				.append("&sort=").append(encode("{\"_submission_time\":1}"));
		if (cursor != null && !cursor.isBlank()) {
			url.append("&query=").append(encode("{\"_submission_time\":{\"$gt\":\"" + cursor + "\"}}"));
		}

		List<SourceRecord> records = new ArrayList<>();
		String next = url.toString();
		while (next != null && records.size() < limit) {
			JsonNode page = http.getJson(connector.getServerUrl(), next, auth(secret));
			for (JsonNode item : page.path("results")) {
				if (records.size() >= limit) break;
				records.add(toRecord(item));
			}
			JsonNode link = page.path("next");
			next = link.isString() && !link.asString().isBlank() ? link.asString() : null;
		}
		return records;
	}

	private static SourceRecord toRecord(JsonNode item) {
		Map<String, Object> fields = new LinkedHashMap<>();
		for (Map.Entry<String, JsonNode> entry : item.properties()) {
			fields.put(entry.getKey(), ConnectorValues.plain(entry.getValue()));
		}
		String id = item.hasNonNull("_uuid") ? item.path("_uuid").asString() : item.path("_id").asString("");
		return new SourceRecord(id, item.path("_submission_time").asString(""), fields);
	}

	private static String assetUrl(ConnectorEntity connector) {
		return connector.getServerUrl() + "/api/v2/assets/" + encode(connector.getSourceRef().trim());
	}

	private static String label(JsonNode item) {
		JsonNode label = item.path("label");
		if (label.isArray() && !label.isEmpty()) return label.get(0).asString("");
		return label.isString() ? label.asString() : item.path("name").asString("");
	}

	private static String auth(String token) {
		return "Token " + token;
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}
}
