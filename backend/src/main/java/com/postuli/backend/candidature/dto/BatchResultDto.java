package com.postuli.backend.candidature.dto;

import java.util.List;

/** Réponse de la candidature groupée : ce qui a été créé, et ce qui a été refusé (sans annuler le reste). */
public record BatchResultDto(List<CandidatureDto> creees, List<EchecDto> echecs) {
}
