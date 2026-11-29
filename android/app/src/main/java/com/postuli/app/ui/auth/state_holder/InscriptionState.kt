package com.postuli.app.ui.auth.state_holder

/** Tout ce que l'écran d'inscription affiche. */
data class InscriptionState(
    val nom: String = "",
    val prenom: String = "",
    val email: String = "",
    val motDePasse: String = "",
    val confirmation: String = "",
    val erreurNom: String? = null,
    val erreurPrenom: String? = null,
    val erreurEmail: String? = null,
    val erreurMotDePasse: String? = null,
    val erreurConfirmation: String? = null,
    val isLoading: Boolean = false,
    val error: String = "",
    /** Passe à true quand le compte est créé (l'étudiante est alors connectée). */
    val estInscrit: Boolean = false
)
