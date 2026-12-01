package com.postuli.backend.offre.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Corps de POST /api/v1/admin/offres (création d'une offre par l'administrateur, BF11).
 * La source n'est pas dans la requête : une offre créée ici est toujours MANUELLE.
 * ville (facultative, correctif 06) : ville de l'offre si elle diffère de celle de l'établissement.
 */
public record OffreRequestDto(
		@NotNull(message = "est obligatoire") Long etablissementId,
		@NotBlank(message = "est obligatoire") String titre,
		@NotNull(message = "est obligatoire") TypeOffre type,
		@NotBlank(message = "est obligatoire") String domaine,
		@PositiveOrZero(message = "ne peut pas être négatif") Integer nbPlaces,
		LocalDate dateOuverture,
		LocalDate dateLimite,
		String lienOfficiel,
		@NotNull(message = "est obligatoire") StatutOffre statut,
		List<@Valid @NotNull ConditionRequestDto> conditions,
		List<@NotNull TypeDocument> piecesRequises,
		Map<String, Object> formuleScore,
		@PositiveOrZero(message = "ne peut pas être négatif") Double seuilAnneePrecedente,
		@Size(max = 100, message = "100 caractères maximum") String ville) {

	/** La date limite ne peut pas précéder la date d'ouverture. */
	@AssertTrue(message = "la date limite doit être postérieure ou égale à la date d'ouverture")
	public boolean isDatesCoherentes() {
		return dateOuverture == null || dateLimite == null || !dateLimite.isBefore(dateOuverture);
	}
}
