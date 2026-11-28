package com.postuli.backend.dossier.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.postuli.backend.offre.TypeOffre;

/** Réponse de GET et PUT /api/v1/dossier : le dossier complet, ses documents et sa complétude. */
public record DossierDto(
		Long id,
		String cin,
		LocalDate dateNaissance,
		String lieuNaissance,
		String telephone,
		String adresse,
		String bacSection,
		Integer bacAnnee,
		Double bacMoyenne,
		String licence,
		String parcours,
		String etablissementOrigine,
		Double moyL1,
		Double moyL2,
		Double moyL3,
		String mention,
		String session,
		Integer nbRedoublements,
		Integer anneeObtention,
		List<String> domaines,
		List<TypeOffre> typesSouhaites,
		List<String> villes,
		List<DocumentDto> documents,
		CompletudeDto completude,
		int version,
		Instant updatedAt) {
}
