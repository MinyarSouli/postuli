package com.postuli.app.ui.auth.state_holder

/**
 * Vérifications du formulaire avant l'envoi au serveur (mêmes règles que le backend) :
 * l'étudiante voit l'erreur sous le champ sans attendre le réseau. Le serveur revérifie de toute façon.
 */
object ValidationAuth {
    const val MOT_DE_PASSE_MIN = 8
    const val MOT_DE_PASSE_MAX = 72

    private val FORMAT_EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    /** Message d'erreur pour l'email, ou null s'il est correct. */
    fun erreurEmail(email: String): String? = when {
        email.isBlank() -> "Saisis ton adresse email."
        !FORMAT_EMAIL.matches(email.trim()) -> "Adresse email invalide."
        else -> null
    }

    /** Message d'erreur pour le mot de passe, ou null s'il est correct. */
    fun erreurMotDePasse(motDePasse: String): String? = when {
        motDePasse.isEmpty() -> "Saisis ton mot de passe."
        motDePasse.length < MOT_DE_PASSE_MIN -> "Au moins $MOT_DE_PASSE_MIN caractères."
        motDePasse.length > MOT_DE_PASSE_MAX -> "$MOT_DE_PASSE_MAX caractères au maximum."
        else -> null
    }

    /** Message d'erreur pour un champ texte obligatoire (nom, prénom), ou null. */
    fun erreurObligatoire(valeur: String, nomDuChamp: String): String? =
        if (valeur.isBlank()) "Saisis ton $nomDuChamp." else null
}
