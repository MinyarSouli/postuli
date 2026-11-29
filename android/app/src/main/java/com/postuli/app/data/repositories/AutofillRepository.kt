package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.remote.dto.MappingDto

/**
 * Remplissage des formulaires (BF24, BF25). Contrairement au reste de l'app, il demande le réseau :
 * le formulaire lui-même est une page web, et l'envoi automatique est fait par le serveur.
 */
interface AutofillRepository {
    /** Le formulaire de l'établissement de l'offre (HttpException 404 s'il n'est pas connu). */
    suspend fun getFormulaire(offreId: Long): MappingDto

    /**
     * Envoi automatique de la candidature à cette offre par le serveur (faux site seulement), puis relecture des
     * candidatures (le statut ENVOYEE_CONFIRMEE arrive dans Room, et une notification le signale).
     */
    suspend fun envoyerAutomatiquement(offreId: Long)
}
