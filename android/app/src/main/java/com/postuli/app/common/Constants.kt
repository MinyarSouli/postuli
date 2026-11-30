package com.postuli.app.common

object Constants {
    /**
     * Adresse de l'API, vue depuis le téléphone.
     * - Vrai téléphone sur le même Wi-Fi : http://<IP Wi-Fi du PC>:8080/api/v1/ (ipconfig → « Carte réseau sans fil Wi-Fi »).
     * - Émulateur : http://10.0.2.2:8080/api/v1/ (10.0.2.2 = le PC vu depuis l'émulateur).
     * Si l'IP du PC change, la modifier ici ET dans app/src/debug/res/xml/network_security_config.xml.
     */
    const val BASE_URL = "http://192.168.1.37:8080/api/v1/"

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
