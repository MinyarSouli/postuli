package com.postuli.app.ui.parametres_serveur.state_holder

/** Tout ce que l'écran Paramètres serveur affiche (correctif 04). */
data class ParametresServeurState(
    /** Adresse utilisée maintenant, ex. « 192.168.1.111:8080 ». */
    val adresse: String = "",
    /** Le serveur répond-il à cette adresse ? null pendant la vérification. */
    val repond: Boolean? = null,
    /** Adresse saisie à la main. */
    val saisie: String = "",
    val isLoading: Boolean = false,
    val message: String = "",
    val error: String = ""
)
