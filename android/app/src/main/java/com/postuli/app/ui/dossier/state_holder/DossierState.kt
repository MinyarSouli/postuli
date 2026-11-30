package com.postuli.app.ui.dossier.state_holder

import com.postuli.app.domain.models.DossierComplet

/** Tout ce que l'onglet Dossier affiche (même principe que OffreListState). */
data class DossierState(
    /** Dossier, pièces et complétude lus dans Room ; dossier null tant qu'il n'a jamais été téléchargé. */
    val dossierComplet: DossierComplet? = null,
    /** Relecture depuis le serveur en cours. */
    val isLoading: Boolean = false,
    /** Message de la dernière relecture ratée ; vide si elle a réussi. */
    val error: String = "",
    /** Vrai dès que Room a répondu une première fois. */
    val cacheLu: Boolean = false,
    /** Faux quand le téléphone n'a aucun réseau (bandeau « Hors ligne »). */
    val reseauDisponible: Boolean = true
)
