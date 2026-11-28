package com.postuli.backend.dossier.dto;

import java.util.List;

import com.postuli.backend.dossier.TypeDocument;

/**
 * Indicateur de complétude du dossier (BF7) : pourcentage rempli, champs vides (noms JSON, ex. « moyL3 »)
 * et pièces obligatoires pas encore téléversées.
 */
public record CompletudeDto(
		int pourcentage,
		List<String> champsManquants,
		List<TypeDocument> piecesManquantes) {
}
