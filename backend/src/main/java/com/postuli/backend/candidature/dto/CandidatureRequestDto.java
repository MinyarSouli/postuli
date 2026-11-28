package com.postuli.backend.candidature.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Corps de POST /api/v1/candidatures (et un élément de /batch). Le score est calculé par le juge de l'app
 * et enregistré sans être recalculé (section 10) ; il est facultatif si l'offre n'a pas de formule.
 */
public record CandidatureRequestDto(
		@NotNull(message = "est obligatoire") Long offreId,
		@PositiveOrZero(message = "ne peut pas être négatif") Double scoreCalcule) {
}
