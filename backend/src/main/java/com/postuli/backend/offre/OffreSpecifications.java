package com.postuli.backend.offre;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

/**
 * Construit la requête de recherche des offres morceau par morceau :
 * chaque filtre n'est ajouté que si l'étudiante l'a fourni.
 */
public final class OffreSpecifications {

	private OffreSpecifications() {
	}

	/**
	 * Offres visibles par une étudiante (jamais A_VALIDER), filtrées par les paramètres renseignés.
	 *
	 * @param ouvertes   si vrai : seulement les offres OUVERTE dont la date limite n'est pas dépassée
	 * @param aujourdhui date du jour, comparée à la date limite
	 */
	public static Specification<Offre> visiblesFiltrees(String domaine, TypeOffre type, String ville,
			boolean ouvertes, LocalDate aujourdhui) {
		return (root, query, cb) -> {
			List<Predicate> conditions = new ArrayList<>();

			if (ouvertes) {
				conditions.add(cb.equal(root.get("statut"), StatutOffre.OUVERTE));
				conditions.add(cb.or(
						cb.isNull(root.get("dateLimite")),
						cb.greaterThanOrEqualTo(root.get("dateLimite"), aujourdhui)));
			} else {
				conditions.add(cb.notEqual(root.get("statut"), StatutOffre.A_VALIDER));
			}
			if (estRenseigne(domaine)) {
				conditions.add(cb.equal(cb.lower(root.get("domaine")), domaine.trim().toLowerCase()));
			}
			if (type != null) {
				conditions.add(cb.equal(root.get("type"), type));
			}
			if (estRenseigne(ville)) {
				// Ville de l'offre, sinon celle de l'établissement (correctif 06)
				conditions.add(cb.equal(
						cb.lower(cb.coalesce(root.<String>get("ville"), root.get("etablissement").<String>get("ville"))),
						ville.trim().toLowerCase()));
			}
			return cb.and(conditions.toArray(Predicate[]::new));
		};
	}

	private static boolean estRenseigne(String valeur) {
		return valeur != null && !valeur.isBlank();
	}
}
