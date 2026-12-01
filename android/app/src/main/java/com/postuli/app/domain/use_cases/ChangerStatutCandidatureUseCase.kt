package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.toCandidature
import com.postuli.app.data.repositories.CandidatureRepository
import com.postuli.app.domain.models.StatutCandidature
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * Mise à jour du statut par l'étudiante (BF18, section 10) : « J'ai envoyé ma candidature » (ENVOYEE_DECLAREE),
 * puis En étude / Acceptée / Refusée / Liste d'attente. Transitions vérifiées comme sur le serveur ;
 * ENVOYEE_CONFIRMEE n'est jamais choisi par l'étudiante (seul le serveur le pose).
 */
class ChangerStatutCandidatureUseCase @Inject constructor(
    private val repository: CandidatureRepository
) {
    /** [numeroDossier] : numéro lu sur la confirmation du site, gardé avec ENVOYEE_DECLAREE (correctif 07). */
    operator fun invoke(offreId: Long, statut: StatutCandidature, numeroDossier: String? = null): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        val candidature = repository.trouverCandidature(offreId)?.toCandidature()
        if (candidature == null) {
            emit(Resource.Error("Candidature introuvable."))
            return@flow
        }
        // Le point de départ est le dernier statut confirmé par le serveur
        if (!candidature.statut.peutPasserA(statut)) {
            emit(Resource.Error("Passage de « ${candidature.statut.libelle} » à « ${statut.libelle} » impossible."))
            return@flow
        }
        repository.changerStatut(offreId, statut, numeroDossier)
        emit(Resource.Success(Unit))
    }
}
