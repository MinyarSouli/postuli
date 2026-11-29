package com.postuli.app.ui.offre_list.state_holder

import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.Offre

/** Tout ce que la liste des offres affiche (comme CoinListState dans Crypto, plus les filtres). */
data class OffreListState(
    val offres: List<Offre> = emptyList(),
    val isLoading: Boolean = false,
    val error: String = "",
    val filtres: FiltresOffres = FiltresOffres(),
    /** Choix proposés dans les menus Domaine et Ville : valeurs vues dans les offres déjà reçues. */
    val domainesDisponibles: List<String> = emptyList(),
    val villesDisponibles: List<String> = emptyList()
)
