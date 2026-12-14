// Source ODK Central (API v1 et OData) pour les connecteurs de collecte - B43.
package com.ong.se.collection.application;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.ong.se.collection.domain.ConnectorEntity;
import com.ong.se.common.error.ValidationException;

import tools.jackson.databind.JsonNode;

/**
 * ODK Central, authentification HTTP Basic (compte de service : e-mail et mot de passe).
 * <ul>
 * <li>{@code sourceRef} : {@code <idProjet>/<idFormulaire>}, ex. {@code 3/enquete_menage}.</li>
 * <li>Champs : {@code GET /v1/projects/{p}/forms/{f}/fields?odata=false}.</li>
 * <li>Soumissions : OData {@code GET /v1/projects/{p}/forms/{f}.svc/Submissions}, triees et
 * filtrees sur {@code __system/submissionDate} ; les groupes sont aplatis en chemins.</li>
 * </ul>
 */
@Component
public class OdkCentralSource implements ConnectorSource {

	private static final int PAGE_SIZE = 500;

	private final ConnectorHttp http;

	public OdkCentralSource(ConnectorHttp http) {
		this.http = http;
	}

	@Override
	public ConnectorEntity.Provider provider() {
		return ConnectorEntity.Provider.ODK_CENTRAL;
	}

	@Override
	public List<SourceField> fields(ConnectorEntity connector, String secret) {
		String url = formUrl(connector) + "/fields?odata=false";
		JsonNode list = http.getJson(connector.getServerUrl(), url, auth(connector, secret));

		List<SourceField> fields = new ArrayList<>();
		for (JsonNode item : list) {
			String type = item.path("type").asString("");
			if ("structure".equals(type) || "repeat".equals(type)) continue;
			String path = item.path("path").asString("").replaceFirst("^/", "");
			if (path.isBlank() || path.startsWith("meta/")) continue;
			fields.add(new SourceField(path, item.path("name").asString(path), type));
		}
		return fields;
	}

	@Override
	public List<SourceRecord> fetchSince(ConnectorEntity connector, String secret, String cursor, int limit) {
		StringBuilder url = new StringBuilder(formUrl(connector))
				.append(".svc/Submissions?$top=").append(PAGE_SIZE)
				.append("&$orderby=").append(encode("__system/submissionDate asc"));
		if (cursor != null && !cursor.isBlank()) {
			url.append("&$filter=").append(encode("__system/submissionDate gt " + cursor));
		}

		List<SourceRecord> records = new ArrayList<>();
		String next = url.toString();
		while (next != null && records.size() < limit) {
			JsonNode page = http.getJson(connector.getServerUrl(), next, auth(connector, secret));
			for (JsonNode item : page.path("value")) {
				if (records.size() >= limit) break;
				records.add(toRecord(item));
			}
			JsonNode link = page.path("@odata.nextLink");
			next = link.isString() && !link.asString().isBlank() ? link.asString() : null;
		}
		return records;
	}

	private static SourceRecord toRecord(JsonNode item) {
		Map<String, Object> fields = new LinkedHashMap<>();
		ConnectorValues.flatten("", item, fields);
		String id = item.path("__id").asString("");
		String submittedAt = item.path("__system").path("submissionDate").asString("");
		return new SourceRecord(id, submittedAt, fields);
	}

	private static String formUrl(ConnectorEntity connector) {
		String[] parts = connector.getSourceRef().trim().split("/", 2);
		if (parts.length != 2 || !parts[0].matches("\\d+") || parts[1].isBlank()) {
			throw new ValidationException("sourceRef", "format attendu : idProjet/idFormulaire (ex. 3/enquete_menage)");
		}
		return connector.getServerUrl() + "/v1/projects/" + parts[0] + "/forms/" + encode(parts[1]);
	}

	private static String auth(ConnectorEntity connector, String password) {
		String user = connector.getUsername() == null ? "" : connector.getUsername();
		String token = Base64.getEncoder().encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
		return "Basic " + token;
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
	}
}
