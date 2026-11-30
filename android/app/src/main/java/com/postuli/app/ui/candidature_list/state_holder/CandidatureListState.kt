package com.postuli.app.ui.candidature_list.state_holder

import com.postuli.app.domain.models.Candidature
import java.time.Instant

/** Tout ce que l'écran « Mes candidatures » affiche (même principe que OffreListState). */
data class CandidatureListState(
    val candidatures: List<Candidature> = emptyList(),
    /** Candidatures à envoyer dont la date limite approche (BF19). */
    val urgentes: List<Candidature> = emptyList(),
    /** Relecture depuis le serveur en cours. */
    val isLoading: Boolean = false,
    /** Message de la dernière relecture ratée ; vide si elle a réussi. */
    val error: String = "",
    val misAJourLe: Instant? = null,
    val cacheLu: Boolean = false,
    /** Résultat de la dernière action (changement de statut refusé...) ; vide sinon. */
    val messageAction: String = "",
    /** Faux quand le téléphone n'a aucun réseau (bandeau « Hors ligne »). */
    val reseauDisponible: Boolean = true
)
