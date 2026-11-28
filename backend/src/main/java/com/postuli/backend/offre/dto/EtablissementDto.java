package com.postuli.backend.offre.dto;

/** Établissement tel qu'il apparaît dans le détail d'une offre (avec son site web). */
public record EtablissementDto(Long id, String nom, String ville, String siteWeb) {
}
