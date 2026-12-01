package com.postuli.backend.surveillance;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Un appel à candidature repéré sur une page surveillée (avant d'en faire une offre).
 * Seul le titre est sûr ; le reste est rempli quand la page le donne, sinon null ou vide.
 * Conditions, pièces, formule et seuil ne sont lus que sur les pages structurées (attributs data-* du faux site).
 *
 * @param typeTexte    texte du type de formation (ex. « Mastère professionnel »), pour deviner le type de l'offre
 * @param conditions   conditions lues : codes de l'API (LICENCE_ACCEPTEE, MOYENNE_MIN...), pas encore vérifiés
 * @param pieces       codes des pièces demandées (CIN, CV...), pas encore vérifiés
 * @param formule      formule au format de formule_score (moy_l1, moy_l2, moy_l3, diviseur), vide si absente
 * @param ville        ville de la formation (.appel-ville, correctif 06), null si la page ne la donne pas
 */
public record AppelDetecte(String titre, String lien, LocalDate dateLimite, String domaine, String texte,
		String typeTexte, LocalDate dateOuverture, List<ConditionLue> conditions, List<String> pieces,
		Map<String, Object> formule, Double seuil, String ville) {

	/** Une condition telle qu'écrite sur la page : type, valeur et cible (null sauf pour MOYENNE_MIN). */
	public record ConditionLue(String type, String valeur, String cible) {
	}

	/** Appel lu sur une page quelconque : titre, lien, date limite et domaine seulement. */
	public static AppelDetecte simple(String titre, String lien, LocalDate dateLimite, String domaine, String texte) {
		return new AppelDetecte(titre, lien, dateLimite, domaine, texte, null, null, List.of(), List.of(), Map.of(), null,
				null);
	}
}
