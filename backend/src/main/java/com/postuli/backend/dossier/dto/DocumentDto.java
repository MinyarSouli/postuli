package com.postuli.backend.dossier.dto;

import java.time.Instant;

import com.postuli.backend.dossier.TypeDocument;

/** Métadonnées d'un document du dossier. Le chemin sur le disque reste interne au serveur. */
public record DocumentDto(
		Long id,
		TypeDocument type,
		String nomFichier,
		long taille,
		Instant uploadedAt) {
}
