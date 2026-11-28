package com.postuli.app.common

object Constants {
    /**
     * Adresse de l'API. 10.0.2.2 = le PC vu depuis l'émulateur ; pour le vrai téléphone,
     * elle sera remplacée par l'adresse IP du PC en phase 8.
     */
    const val BASE_URL = "http://10.0.2.2:8080/api/v1/"

    /** Nom du paramètre de navigation qui porte l'identifiant d'une offre (écran de détail, phase 9). */
    const val PARAM_OFFRE_ID = "offreId"
}
