package com.postuli.app.ui.offre_detail.state_holder

import com.postuli.app.domain.models.OffreDetail

/** Tout ce que le détail d'une offre affiche (comme CoinDetailState dans Crypto). */
data class OffreDetailState(
    val offreDetail: OffreDetail? = null,
    val isLoading: Boolean = false,
    val error: String = ""
)
