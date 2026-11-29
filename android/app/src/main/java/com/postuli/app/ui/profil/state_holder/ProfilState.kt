package com.postuli.app.ui.profil.state_holder

import com.postuli.app.domain.models.Etudiant

/** Tout ce que l'écran Profil affiche. */
data class ProfilState(
    val etudiant: Etudiant? = null,
    val isLoading: Boolean = false,
    val error: String = "",
    /** Vrai si le dossier a des modifications pas encore envoyées (elles seraient perdues à la déconnexion). */
    val modificationsEnAttente: Boolean = false,
    /** Passe à true après la déconnexion : l'écran revient alors à la connexion. */
    val estDeconnecte: Boolean = false
)
