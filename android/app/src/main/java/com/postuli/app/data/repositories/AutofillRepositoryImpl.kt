package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.local.dao.CandidatureDao
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.data_sources.remote.dto.MappingDto
import com.postuli.app.data.sync.SynchronisationCandidatures
import javax.inject.Inject

/** Formulaire et envoi automatique : API, puis mise à jour du cache des candidatures. */
class AutofillRepositoryImpl @Inject constructor(
    private val api: PostuliApi,
    private val candidatureDao: CandidatureDao,
    private val synchronisation: SynchronisationCandidatures
) : AutofillRepository {

    override suspend fun getFormulaire(offreId: Long): MappingDto = api.getFormulaireOffre(offreId)

    override suspend fun envoyerAutomatiquement(offreId: Long) {
        val candidature = candidatureDao.trouverCandidature(offreId)
            ?: throw IllegalStateException("Postule d'abord à cette offre.")
        val serveurId = candidature.serveurId
            ?: throw IllegalStateException("Ta candidature n'est pas encore enregistrée par le serveur : attends le réseau.")
        api.envoyerAutomatiquement(serveurId)
        // Relecture : le statut confirmé par le serveur remplace le cache et déclenche la notification « envoyée »
        synchronisation.relire(candidature.etudiantId)
    }
}
