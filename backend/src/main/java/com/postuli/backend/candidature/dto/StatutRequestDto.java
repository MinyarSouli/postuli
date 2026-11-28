package com.postuli.backend.candidature.dto;

import com.postuli.backend.candidature.StatutCandidature;
import jakarta.validation.constraints.NotNull;

/** Corps de PATCH /api/v1/candidatures/{id}/statut : le nouveau statut choisi par l'étudiante. */
public record StatutRequestDto(@NotNull(message = "est obligatoire") StatutCandidature statut) {
}
