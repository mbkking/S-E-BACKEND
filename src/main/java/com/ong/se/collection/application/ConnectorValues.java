// Conversion des valeurs JSON des sources externes - B43.
package com.ong.se.collection.application;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;

/** Outils partages par les sources : valeurs Java simples et aplatissement des groupes. */
final class ConnectorValues {

	private ConnectorValues() {
	}

	/** Valeur Java simple : chaine, nombre, booleen, liste ou objet ; null pour JSON null. */
	static Object plain(JsonNode node) {
		if (node == null || node.isNull() || node.isMissingNode()) return null;
		if (node.isString()) return node.asString();
		if (node.isNumber()) return node.numberValue();
		if (node.isBoolean()) return node.asBoolean();
		if (node.isArray()) {
			List<Object> items = new ArrayList<>();
			node.forEach(item -> items.add(plain(item)));
			return items;
		}
		Map<String, Object> map = new LinkedHashMap<>();
		for (Map.Entry<String, JsonNode> entry : node.properties()) {
			map.put(entry.getKey(), plain(entry.getValue()));
		}
		return map;
	}

	/**
	 * Aplatit les groupes ODK ({"menage": {"taille": 4}} -> "menage/taille"). Une liste
	 * (groupe repete) reste une valeur : elle n'est pas importee question par question.
	 * Une valeur GeoJSON ({"type": "Point", "coordinates": [...]}) reste un objet.
	 */
	static void flatten(String prefix, JsonNode node, Map<String, Object> out) {
		for (Map.Entry<String, JsonNode> entry : node.properties()) {
			String key = entry.getKey();
			if (key.startsWith("__") || key.startsWith("@odata")) continue;
			String path = prefix.isEmpty() ? key : prefix + "/" + key;
			JsonNode value = entry.getValue();
			if (value.isObject() && !isGeoJson(value)) {
				flatten(path, value, out);
			} else {
				out.put(path, plain(value));
			}
		}
	}

	private static boolean isGeoJson(JsonNode value) {
		return value.has("type") && value.has("coordinates");
	}
}
