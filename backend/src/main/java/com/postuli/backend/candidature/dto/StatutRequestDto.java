package com.postuli.backend.candidature.dto;

import com.postuli.backend.candidature.StatutCandidature;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corps de PATCH /api/v1/candidatures/{id}/statut : le nouveau statut choisi par l'étudiante.
 * numeroDossier (facultatif, correctif 07) : avec ENVOYEE_DECLAREE, le numéro affiché par le site après l'envoi
 * fait par l'étudiante (lu par l'app sur la page de confirmation) ; il permet de retrouver la décision publiée.
 */
public record StatutRequestDto(
		@NotNull(message = "est obligatoire") StatutCandidature statut,
		@Size(max = 20, message = "20 caractères maximum") String numeroDossier) {

	public StatutRequestDto(StatutCandidature statut) {
		this(statut, null);
	}
}
