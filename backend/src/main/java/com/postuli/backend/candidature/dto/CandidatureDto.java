package com.postuli.backend.candidature.dto;

import java.time.Instant;

import com.postuli.backend.candidature.StatutCandidature;

/** Une candidature telle que l'app la reçoit. Le snapshot du dossier reste sur le serveur. */
public record CandidatureDto(
		Long id,
		OffreCandidatureDto offre,
		StatutCandidature statut,
		Double scoreCalcule,
		Instant dateEnvoi,
		Instant updatedAt,
		/** Numéro de dossier du faux site (envoi automatique), null sinon (correctif 06). */
		String numeroDossier,
		/** Date de la décision de l'établissement lue sur sa page Résultats, null sinon. */
		Instant dateDecision) {
}
