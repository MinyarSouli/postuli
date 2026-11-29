package com.postuli.backend.autofill;

import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.etudiant.Etudiant;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Valeurs à mettre dans un formulaire : pour chaque correspondance « champ du site ↔ champ du dossier », la valeur
 * du dossier (ou du compte, pour nom, prénom et email), au format des champs HTML : date « yyyy-MM-dd », nombre avec
 * un point (« 13.5 »). Un champ vide dans le dossier n'est pas rempli. La même liste de noms est utilisée par l'app.
 */
public final class ValeursDossier {

	private ValeursDossier() {
	}

	public static Map<String, String> valeurs(List<FieldMapping> correspondances, Dossier dossier, Etudiant etudiante) {
		Map<String, String> valeurs = new LinkedHashMap<>();
		for (FieldMapping correspondance : correspondances) {
			String valeur = lire(correspondance.getChampDossier(), dossier, etudiante);
			if (valeur != null && !valeur.isBlank()) {
				valeurs.put(correspondance.getChampSite(), valeur);
			}
		}
		return valeurs;
	}

	/** Valeur d'un champ du dossier par son nom JSON (celui de GET /dossier), ou null s'il est inconnu ou vide. */
	static String lire(String champ, Dossier dossier, Etudiant etudiante) {
		Object valeur = switch (champ) {
			case "nom" -> etudiante.getNom();
			case "prenom" -> etudiante.getPrenom();
			case "email" -> etudiante.getEmail();
			case "cin" -> dossier.getCin();
			case "dateNaissance" -> dossier.getDateNaissance();
			case "lieuNaissance" -> dossier.getLieuNaissance();
			case "telephone" -> dossier.getTelephone();
			case "adresse" -> dossier.getAdresse();
			case "bacSection" -> dossier.getBacSection();
			case "bacAnnee" -> dossier.getBacAnnee();
			case "bacMoyenne" -> dossier.getBacMoyenne();
			case "licence" -> dossier.getLicence();
			case "parcours" -> dossier.getParcours();
			case "etablissementOrigine" -> dossier.getEtablissementOrigine();
			case "moyL1" -> dossier.getMoyL1();
			case "moyL2" -> dossier.getMoyL2();
			case "moyL3" -> dossier.getMoyL3();
			case "mention" -> dossier.getMention();
			case "session" -> dossier.getSession();
			case "nbRedoublements" -> dossier.getNbRedoublements();
			case "anneeObtention" -> dossier.getAnneeObtention();
			default -> null;
		};
		if (valeur instanceof Double nombre) {
			return BigDecimal.valueOf(nombre).stripTrailingZeros().toPlainString();
		}
		return valeur == null ? null : valeur.toString();
	}
}
