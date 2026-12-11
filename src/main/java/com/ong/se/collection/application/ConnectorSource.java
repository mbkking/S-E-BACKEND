// Contrat commun des sources de collecte externes (KoboToolbox, ODK Central) - B43.
package com.ong.se.collection.application;

import java.util.List;
import java.util.Map;

import com.ong.se.collection.domain.ConnectorEntity;

/** Une plateforme de collecte d'ou l'on recupere des soumissions. */
public interface ConnectorSource {

	/** Une soumission source : identifiant, date de soumission (ISO) et champs a plat ("groupe/question"). */
	record SourceRecord(String id, String submittedAt, Map<String, Object> fields) {
	}

	/** Un champ du formulaire source, pour la correspondance avec les questions BINOV. */
	record SourceField(String path, String label, String type) {
	}

	ConnectorEntity.Provider provider();

	/** Champs du formulaire source ; sert aussi de test de connexion. */
	List<SourceField> fields(ConnectorEntity connector, String secret);

	/**
	 * Soumissions posterieures a {@code cursor} (date ISO de soumission, exclue), dans l'ordre
	 * chronologique, au plus {@code limit}.
	 */
	List<SourceRecord> fetchSince(ConnectorEntity connector, String secret, String cursor, int limit);
}
