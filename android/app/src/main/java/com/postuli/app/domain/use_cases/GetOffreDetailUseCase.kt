package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.OffreEntity
import com.postuli.app.data.data_sources.local.entities.toOffreDetail
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.OffreDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

/**
 * Détail d'une offre (BF10) lu dans Room, comme GetCoinDetailUseCase dans Crypto mais offline-first.
 * Success(null) = détail jamais téléchargé (ou offre absente du cache).
 */
class GetOffreDetailUseCase @Inject constructor(
    private val repository: OffreRepository
) {
    operator fun invoke(offreId: Long): Flow<Resource<OffreDetail?>> =
        repository.getOffre(offreId)
            .map<OffreEntity?, Resource<OffreDetail?>> { Resource.Success(it?.toOffreDetail()) }
            .onStart { emit(Resource.Loading()) }
            .catch { emit(Resource.Error("Impossible de lire l'offre enregistrée sur le téléphone.")) }
}
