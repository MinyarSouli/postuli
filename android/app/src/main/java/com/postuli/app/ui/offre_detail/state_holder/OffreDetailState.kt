package com.postuli.app.ui.offre_detail.state_holder

import com.postuli.app.domain.models.Candidature
import com.postuli.app.domain.models.Jugement
import com.postuli.app.domain.models.OffreDetail

/** Tout ce que le détail d'une offre affiche (comme CoinDetailState dans Crypto, plus le cache et le juge). */
data class OffreDetailState(
    /** Détail lu dans Room ; null tant qu'il n'a jamais été téléchargé. */
    val offreDetail: OffreDetail? = null,
    /** Verdict du juge ; null tant que le dossier n'est pas sur le téléphone. */
    val jugement: Jugement? = null,
    /** Mise à jour depuis le serveur en cours. */
    val isLoading: Boolean = false,
    /** Message de la dernière mise à jour ratée ; vide si elle a réussi. */
    val error: String = "",
    /** Vrai dès que Room a répondu une première fois. */
    val cacheLu: Boolean = false,
    /** Ma candidature à cette offre, si j'ai déjà postulé (lue dans Room). */
    val candidature: Candidature? = null,
    /** Création de la candidature en cours (sur le téléphone). */
    val postulationEnCours: Boolean = false,
    /** Message si la postulation est refusée par le téléphone (offre fermée, doublon...). */
    val messagePostulation: String = "",
    /** Faux quand le téléphone n'a aucun réseau (bandeau « Hors ligne »). */
    val reseauDisponible: Boolean = true
)
