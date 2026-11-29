package com.postuli.app.ui.auth.state_holder

/** Tout ce que l'écran de connexion affiche. */
data class ConnexionState(
    val email: String = "",
    val motDePasse: String = "",
    val erreurEmail: String? = null,
    val erreurMotDePasse: String? = null,
    val isLoading: Boolean = false,
    val error: String = "",
    /** Passe à true quand la connexion a réussi : l'écran ouvre alors l'onglet Offres. */
    val estConnecte: Boolean = false
)
