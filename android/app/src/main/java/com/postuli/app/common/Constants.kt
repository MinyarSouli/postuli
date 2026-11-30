package com.postuli.app.common

object Constants {
    /**
     * Adresse de l'API. Retrofit est créé avec elle, mais en debug HoteInterceptor la remplace par l'adresse du PC
     * trouvée automatiquement (mDNS, balayage du réseau) ou saisie dans Paramètres serveur (correctif 04) : elle
     * ne sert plus que de première adresse essayée. Plus besoin de la changer quand l'IP du PC change.
     * En release, elle est utilisée telle quelle.
     */
    const val BASE_URL = "http://192.168.1.111:8080/api/v1/"

    /** Nom du paramètre de navigation qui porte l'identifiant d'une offre (écran de détail, phase 9). */
    const val PARAM_OFFRE_ID = "offreId"

    /** Âge maximal du cache Room (6 h, section 4.4) : au-delà, l'écran demande une mise à jour au serveur. */
    const val DUREE_VALIDITE_CACHE_MS = 6 * 60 * 60 * 1000L

    /** Vérification des nouvelles offres quand l'app est au premier plan (correctif 03) : toutes les 30 secondes. */
    const val INTERVALLE_VERIFICATION_PREMIER_PLAN_MS = 30 * 1000L

    /** Message affiché quand le serveur ne répond pas (pas de réseau, backend arrêté, pare-feu). */
    const val MESSAGE_SERVEUR_INJOIGNABLE =
        "Impossible de joindre le serveur. Vérifie ta connexion Wi-Fi et que le serveur est lancé."
}
