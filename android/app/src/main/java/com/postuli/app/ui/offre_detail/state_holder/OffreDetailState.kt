package com.postuli.app.ui.offre_detail.state_holder

import com.postuli.app.domain.models.OffreDetail

/** Tout ce que le détail d'une offre affiche (comme CoinDetailState dans Crypto, plus le cache). */
data class OffreDetailState(
    /** Détail lu dans Room ; null tant qu'il n'a jamais été téléchargé. */
    val offreDetail: OffreDetail? = null,
    /** Mise à jour depuis le serveur en cours. */
    val isLoading: Boolean = false,
    /** Message de la dernière mise à jour ratée ; vide si elle a réussi. */
    val error: String = "",
    /** Vrai dès que Room a répondu une première fois. */
    val cacheLu: Boolean = false
)
