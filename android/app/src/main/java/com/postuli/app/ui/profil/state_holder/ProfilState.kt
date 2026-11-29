package com.postuli.app.ui.profil.state_holder

import com.postuli.app.domain.models.Etudiant

/** Tout ce que l'écran Profil affiche. */
data class ProfilState(
    val etudiant: Etudiant? = null,
    val isLoading: Boolean = false,
    val error: String = "",
    /** Passe à true après la déconnexion : l'écran revient alors à la connexion. */
    val estDeconnecte: Boolean = false
)
