package com.postuli.backend.candidature.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps de POST /api/v1/candidatures/batch (candidature groupée, BF17) : de 1 à 50 offres. */
public record BatchRequestDto(
		@NotNull(message = "est obligatoire")
		@Size(min = 1, max = 50, message = "doit contenir entre 1 et 50 offres")
		List<@Valid @NotNull CandidatureRequestDto> candidatures) {
}
