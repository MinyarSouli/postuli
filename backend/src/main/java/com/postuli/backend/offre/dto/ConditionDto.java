package com.postuli.backend.offre.dto;

import com.postuli.backend.offre.CibleCondition;
import com.postuli.backend.offre.TypeCondition;

/** Une condition d'admission ; {@code cible} n'est rempli que pour MOYENNE_MIN. */
public record ConditionDto(Long id, TypeCondition type, String valeur, CibleCondition cible) {
}
