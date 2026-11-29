package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.toDocument
import com.postuli.app.data.data_sources.local.entities.toDossier
import com.postuli.app.data.data_sources.local.entities.toOffreDetail
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.OffreDetailJugee
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

/**
 * Détail d'une offre (BF10) lu dans Room, avec le verdict du juge (BF12 à BF14), comme GetCoinDetailUseCase
 * dans Crypto mais offline-first. Success(null) = détail jamais téléchargé (ou offre absente du cache).
 * Le jugement est recalculé dès que le dossier change (ex. une moyenne corrigée).
 */
class GetOffreDetailUseCase @Inject constructor(
    private val repository: OffreRepository,
    private val dossierRepository: DossierRepository,
    private val jugerOffre: JugerOffreUseCase
) {
    operator fun invoke(offreId: Long): Flow<Resource<OffreDetailJugee?>> =
        combine(
            repository.getOffre(offreId),
            dossierRepository.getDossier(),
            dossierRepository.getDocuments()
        ) { entite, entiteDossier, entitesDocuments ->
            val detail = entite?.toOffreDetail()
            val dossier = entiteDossier?.toDossier()
            val resultat: Resource<OffreDetailJugee?> = Resource.Success(
                detail?.let {
                    OffreDetailJugee(
                        offreDetail = it,
                        jugement = dossier?.let { d -> jugerOffre(it, d, entitesDocuments.mapNotNull { e -> e.toDocument() }) }
                    )
                }
            )
            resultat
        }
            .onStart { emit(Resource.Loading()) }
            .catch { emit(Resource.Error("Impossible de lire l'offre enregistrée sur le téléphone.")) }
}
