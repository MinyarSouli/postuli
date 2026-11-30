package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.toOffre
import com.postuli.app.data.repositories.CandidatureRepository
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.DemandeCandidature
import com.postuli.app.domain.models.StatutEligibilite
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.peutPostuler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * Postuler (BF16, et BF17 pour plusieurs offres) avec le dossier unique et le score du juge de l'app.
 * Marche hors ligne : la candidature est créée sur le téléphone (« À envoyer », en attente de synchronisation),
 * puis SyncWorker l'envoie. Les règles du serveur sont vérifiées avant (offre ouverte, pas de doublon), ainsi que
 * le verdict du juge : on ne postule pas à une offre « Non éligible » (correctif 03).
 * Renvoie le nombre de candidatures créées.
 */
class PostulerUseCase @Inject constructor(
    private val candidatureRepository: CandidatureRepository,
    private val offreRepository: OffreRepository
) {
    operator fun invoke(demandes: List<DemandeCandidature>): Flow<Resource<Int>> = flow {
        emit(Resource.Loading())
        if (demandes.isEmpty()) {
            emit(Resource.Error("Aucune offre choisie."))
            return@flow
        }
        val refus = mutableListOf<String>()
        val acceptees = demandes.distinctBy { it.offreId }.filter { demande ->
            val offre = offreRepository.getOffre(demande.offreId).first()?.toOffre()
            val existante = candidatureRepository.trouverCandidature(demande.offreId)
            when {
                offre == null -> { refus += "offre introuvable"; false }
                !offre.peutPostuler() -> { refus += "« ${offre.titre} » n'accepte pas de candidature en ce moment"; false }
                demande.eligibilite == StatutEligibilite.NON_ELIGIBLE -> {
                    refus += "tu ne remplis pas les conditions de « ${offre.titre} »"; false
                }
                existante != null && !(existante.syncStatus == SyncStatus.FAILED && existante.serveurId == null) -> {
                    refus += "tu as déjà postulé à « ${offre.titre} »"; false
                }
                else -> true
            }
        }
        if (acceptees.isEmpty()) {
            emit(Resource.Error("Impossible de postuler : ${refus.joinToString(" ; ")}."))
            return@flow
        }
        try {
            emit(Resource.Success(candidatureRepository.postuler(acceptees)))
        } catch (e: IllegalStateException) {
            emit(Resource.Error("Connecte-toi pour postuler."))
        }
    }
}
