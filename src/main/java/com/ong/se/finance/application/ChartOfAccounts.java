// Plan de comptes et journaux par defaut d'une organisation (M11, lot 1).
package com.ong.se.finance.application;

import java.util.List;

import com.ong.se.finance.domain.FinJournal;

/**
 * Comptes usuels d'une ONG, d'apres le referentiel OHADA des entites a but non lucratif
 * (SYCEBNL, base SYSCOHADA). Proposition de depart : a faire valider par l'expert-comptable
 * (point 9 de la specification) ; chaque organisation peut ajouter ses sous-comptes.
 */
final class ChartOfAccounts {

	private ChartOfAccounts() {
	}

	record DefaultAccount(String number, String label) {
	}

	record DefaultJournal(String code, String label, FinJournal.Type type) {
	}

	static final List<DefaultAccount> ACCOUNTS = List.of(
			// Classe 1 : ressources durables
			new DefaultAccount("101", "Fonds associatifs sans droit de reprise"),
			new DefaultAccount("130", "Résultat net de l'exercice"),
			new DefaultAccount("141", "Subventions d'investissement"),
			// Classe 2 : immobilisations
			new DefaultAccount("244", "Matériel et mobilier"),
			new DefaultAccount("245", "Matériel de transport"),
			new DefaultAccount("284", "Amortissements du matériel"),
			// Classe 4 : tiers
			new DefaultAccount("401", "Fournisseurs"),
			new DefaultAccount("421", "Personnel, avances et acomptes"),
			new DefaultAccount("422", "Personnel, rémunérations dues"),
			new DefaultAccount("431", "Sécurité sociale"),
			new DefaultAccount("447", "État, impôts retenus à la source"),
			new DefaultAccount("458", "Bailleurs, fonds reçus à affecter (à valider)"),
			// Classe 5 : tresorerie
			new DefaultAccount("521", "Banques"),
			new DefaultAccount("571", "Caisse"),
			new DefaultAccount("585", "Virements de fonds"),
			// Classe 6 : charges
			new DefaultAccount("604", "Achats de matières et fournitures"),
			new DefaultAccount("605", "Autres achats (eau, électricité, carburant)"),
			new DefaultAccount("6055", "Fournitures de bureau"),
			new DefaultAccount("6181", "Voyages et déplacements"),
			new DefaultAccount("622", "Locations et charges locatives"),
			new DefaultAccount("624", "Entretien, réparations et maintenance"),
			new DefaultAccount("625", "Primes d'assurance"),
			new DefaultAccount("628", "Frais de télécommunications"),
			new DefaultAccount("631", "Frais bancaires"),
			new DefaultAccount("632", "Honoraires et rémunérations d'intermédiaires"),
			new DefaultAccount("633", "Formation du personnel et des bénéficiaires"),
			new DefaultAccount("638", "Autres charges externes"),
			new DefaultAccount("641", "Impôts et taxes"),
			new DefaultAccount("661", "Rémunérations du personnel"),
			new DefaultAccount("664", "Charges sociales"),
			new DefaultAccount("681", "Dotations aux amortissements"),
			// Classe 7 : ressources
			new DefaultAccount("711", "Subventions d'exploitation des bailleurs (à valider)"),
			new DefaultAccount("756", "Dons et libéralités reçus"),
			new DefaultAccount("758", "Produits divers"),
			new DefaultAccount("771", "Intérêts et produits financiers"));

	static final List<DefaultJournal> JOURNALS = List.of(
			new DefaultJournal("ACH", "Achats", FinJournal.Type.PURCHASES),
			new DefaultJournal("BQ1", "Banque principale", FinJournal.Type.BANK),
			new DefaultJournal("CA1", "Caisse principale", FinJournal.Type.CASH),
			new DefaultJournal("OD", "Opérations diverses", FinJournal.Type.MISC));

	/** Compte parent du referentiel : le plus long prefixe present (ex. 6055 -> 605). */
	static String parentOf(String number, List<String> existing) {
		for (int length = number.length() - 1; length >= 3; length--) {
			String prefix = number.substring(0, length);
			if (existing.contains(prefix)) return prefix;
		}
		return null;
	}
}
