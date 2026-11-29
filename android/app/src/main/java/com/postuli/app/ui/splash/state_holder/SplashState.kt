package com.postuli.app.ui.splash.state_holder

/** Ce que l'écran de démarrage sait de la session. */
data class SplashState(
    /** null tant que la session n'a pas été lue ; puis true (jeton présent) ou false. */
    val estConnecte: Boolean? = null
)
