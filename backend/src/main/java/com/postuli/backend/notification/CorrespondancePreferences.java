package com.postuli.backend.notification;

import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.offre.Offre;
import java.util.Collection;

/**
 * Une nouvelle offre intéresse-t-elle cette étudiante (BF22) ? On compare seulement ses PRÉFÉRENCES,
 * jamais son éligibilité (section 10 : le juge vit dans l'app, qui l'affiche à l'ouverture de l'offre).
 * Règle : au moins une préférence renseignée ; chaque liste remplie (domaines, types, villes) doit contenir
 * la valeur de l'offre ; une liste vide ne filtre pas. Domaines et villes sans tenir compte des majuscules.
 * La même règle est appliquée par l'app (domain/models/Preferences.kt).
 */
public final class CorrespondancePreferences {

	private CorrespondancePreferences() {
	}

	public static boolean correspond(Dossier dossier, Offre offre) {
		boolean aucunePreference = dossier.getDomaines().isEmpty() && dossier.getTypesSouhaites().isEmpty()
				&& dossier.getVilles().isEmpty();
		if (aucunePreference) {
			return false;
		}
		boolean domaineOk = dossier.getDomaines().isEmpty() || contientSansCasse(dossier.getDomaines(), offre.getDomaine());
		boolean typeOk = dossier.getTypesSouhaites().isEmpty() || dossier.getTypesSouhaites().contains(offre.getType());
		boolean villeOk = dossier.getVilles().isEmpty()
				|| contientSansCasse(dossier.getVilles(), offre.getEtablissement().getVille());
		return domaineOk && typeOk && villeOk;
	}

	private static boolean contientSansCasse(Collection<String> valeurs, String cherchee) {
		return cherchee != null && valeurs.stream().anyMatch(valeur -> valeur.trim().equalsIgnoreCase(cherchee.trim()));
	}
}
