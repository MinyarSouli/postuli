package com.postuli.app.ui.parametres_serveur.state_holder

/** État du bouton « Rechercher le serveur » (correctif 04). */
data class RechercheServeurState(
    val isLoading: Boolean = false,
    /** « Serveur trouvé : 192.168.1.111:8080 » ou le message d'échec. */
    val message: String = "",
    val error: String = "",
    /** Passe à vrai quand un serveur est trouvé : l'écran réessaie alors ce qui avait échoué. */
    val trouve: Boolean = false
)
