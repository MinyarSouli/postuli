package com.postuli.backend.offre.dto;

import java.time.Instant;
import java.time.LocalDate;

import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;

/** Une offre dans la liste GET /api/v1/offres : juste ce qu'il faut pour afficher une carte. */
public record OffreResumeDto(
		Long id,
		String titre,
		TypeOffre type,
		String domaine,
		/** Ville de l'offre, ou à défaut celle de l'établissement (correctif 06). */
		String ville,
		EtablissementResumeDto etablissement,
		Integer nbPlaces,
		LocalDate dateOuverture,
		LocalDate dateLimite,
		StatutOffre statut,
		Instant updatedAt) {
}
