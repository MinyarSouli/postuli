package com.postuli.backend.candidature.dto;

/** Offre refusée dans une candidature groupée, avec le même code que l'erreur simple (CONFLIT, REGLE_METIER...). */
public record EchecDto(Long offreId, String code, String message) {
}
