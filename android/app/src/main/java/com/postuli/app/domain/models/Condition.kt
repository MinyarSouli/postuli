package com.postuli.app.domain.models

/**
 * Une condition d'admission, telle que reçue du serveur (une ligne par valeur acceptée).
 * type : LICENCE_ACCEPTEE, PARCOURS_ACCEPTE, ANNEE_MIN, REDOUBLEMENTS_MAX ou MOYENNE_MIN ;
 * cible n'est rempli que pour MOYENNE_MIN (MOY_L1, MOY_L2, MOY_L3, MOY_GENERALE ou SCORE).
 */
data class Condition(
    val id: Long,
    val type: String,
    val valeur: String,
    val cible: String?
)
