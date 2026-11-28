package com.postuli.backend.candidature.dto;

import java.time.LocalDate;

/** Résumé de l'offre affiché dans une candidature : de quoi la reconnaître et suivre sa date limite. */
public record OffreCandidatureDto(
		Long id,
		String titre,
		String etablissement,
		LocalDate dateLimite) {
}
