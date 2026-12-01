package com.postuli.backend.offre.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.offre.SourceOffre;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;

/**
 * Détail d'une offre (GET /api/v1/offres/{id}) : tout ce dont le juge de l'app a besoin
 * (conditions, pièces demandées, formule de score, seuil de l'année précédente).
 */
public record OffreDetailDto(
		Long id,
		String titre,
		TypeOffre type,
		String domaine,
		/** Ville de l'offre, ou à défaut celle de l'établissement (correctif 06). */
		String ville,
		EtablissementDto etablissement,
		Integer nbPlaces,
		LocalDate dateOuverture,
		LocalDate dateLimite,
		String lienOfficiel,
		StatutOffre statut,
		SourceOffre source,
		List<ConditionDto> conditions,
		List<TypeDocument> piecesRequises,
		Map<String, Object> formuleScore,
		Double seuilAnneePrecedente,
		Instant updatedAt) {
}
