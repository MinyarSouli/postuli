package com.postuli.backend.offre.dto;

import com.postuli.backend.offre.CibleCondition;
import com.postuli.backend.offre.TypeCondition;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Une condition envoyée par l'administrateur. Une ligne par valeur acceptée (section 10). */
public record ConditionRequestDto(
		@NotNull(message = "est obligatoire") TypeCondition type,
		@NotBlank(message = "est obligatoire") String valeur,
		CibleCondition cible) {

	/** Section 10 : la cible est obligatoire pour MOYENNE_MIN, et vide pour les autres types. */
	@AssertTrue(message = "la cible est obligatoire pour MOYENNE_MIN et doit être vide pour les autres types")
	public boolean isCibleCoherente() {
		return type == null || (type == TypeCondition.MOYENNE_MIN) == (cible != null);
	}
}
