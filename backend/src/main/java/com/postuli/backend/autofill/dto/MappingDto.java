package com.postuli.backend.autofill.dto;

import java.util.List;

/**
 * Réponse de GET /api/v1/autofill/mapping/{siteId} et /autofill/offres/{offreId} : le formulaire à ouvrir et la
 * correspondance de ses champs avec ceux du dossier. envoiAutomatique est vrai seulement pour le faux site.
 */
public record MappingDto(
		Long siteId,
		String url,
		boolean envoiAutomatique,
		List<ChampDto> champs) {

	/** Un champ du formulaire (attribut name) et le champ du dossier qui le remplit. */
	public record ChampDto(String champSite, String champDossier) {
	}
}
