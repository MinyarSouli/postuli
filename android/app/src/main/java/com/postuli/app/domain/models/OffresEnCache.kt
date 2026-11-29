package com.postuli.app.domain.models

import java.time.Instant

/**
 * Ce que l'écran des offres affiche, lu dans le cache du téléphone :
 * les offres qui passent les filtres (avec le jugement du juge), les choix des menus (calculés sur TOUT le cache)
 * et la fraîcheur.
 */
data class OffresEnCache(
    val offres: List<OffreJugee>,
    val domainesDisponibles: List<String>,
    val villesDisponibles: List<String>,
    /** Dernière mise à jour réussie de la liste ; null si rien n'a encore été téléchargé. */
    val misAJourLe: Instant?
)
