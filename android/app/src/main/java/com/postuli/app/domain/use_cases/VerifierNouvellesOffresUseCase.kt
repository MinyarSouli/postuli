package com.postuli.app.domain.use_cases

import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.toDocument
import com.postuli.app.data.data_sources.local.entities.toDossier
import com.postuli.app.data.data_sources.local.entities.toOffre
import com.postuli.app.data.data_sources.local.entities.toOffreDetail
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.data.repositories.NotificationRepository
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.NouvelleOffre
import com.postuli.app.domain.models.aSignaler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/**
 * Vérifie les nouvelles offres et les signale (BF22, correctif 03). Utilisé par :
 * - la vérification au premier plan, toutes les 30 secondes (MainViewModel) ;
 * - le bouton « Vérifier maintenant » du Profil ;
 * - VerificationWorker, toutes les 15 minutes en arrière-plan.
 * Étapes : relire la liste sur le serveur (et les détails manquants, dont le juge a besoin), prendre les offres jamais
 * signalées, garder celles qui sont ouvertes, conformes aux préférences et pas « Non éligible », puis notifier.
 * Renvoie le nombre d'offres signalées. Sans dossier sur le téléphone, rien n'est signalé ni marqué comme vu
 * (la prochaine vérification, dossier téléchargé, s'en chargera).
 */
class VerifierNouvellesOffresUseCase @Inject constructor(
    private val offreRepository: OffreRepository,
    private val dossierRepository: DossierRepository,
    private val notificationRepository: NotificationRepository,
    private val jugerOffre: JugerOffreUseCase
) {
    operator fun invoke(): Flow<Resource<Int>> = flow {
        emit(Resource.Loading())
        try {
            offreRepository.verifierNouvellesOffres()
        } catch (e: HttpException) {
            emit(Resource.Error(e.messageApi("Impossible de vérifier les offres (erreur ${e.code()}).")))
            return@flow
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
            return@flow
        }
        val dossier = dossierRepository.getDossier().first()?.toDossier()
        if (dossier == null) {
            emit(Resource.Success(0))
            return@flow
        }
        val documents = dossierRepository.getDocuments().first().mapNotNull { it.toDocument() }
        val aSignaler = offreRepository.prendreOffresNonSignalees()
            .map { entite ->
                val eligibilite = entite.toOffreDetail()?.let { jugerOffre(it, dossier, documents).eligibilite.statut }
                NouvelleOffre(entite.toOffre(), eligibilite)
            }
            .filter { aSignaler(it, dossier) }
        notificationRepository.notifierNouvellesOffres(aSignaler)
        emit(Resource.Success(aSignaler.size))
    }
}
