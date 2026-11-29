package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.toCandidature
import com.postuli.app.data.repositories.CandidatureRepository
import com.postuli.app.domain.models.CandidaturesEnCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import java.time.Instant
import javax.inject.Inject

/** Mes candidatures lues dans Room (BF18) : Loading, puis un Success à chaque changement du cache. */
class GetCandidaturesUseCase @Inject constructor(
    private val repository: CandidatureRepository
) {
    operator fun invoke(): Flow<Resource<CandidaturesEnCache>> =
        combine(repository.getCandidatures(), repository.getDerniereLecture()) { entites, derniere ->
            val resultat: Resource<CandidaturesEnCache> = Resource.Success(
                CandidaturesEnCache(
                    candidatures = entites.map { it.toCandidature() },
                    misAJourLe = derniere?.let { Instant.ofEpochMilli(it) }
                )
            )
            resultat
        }
            .onStart { emit(Resource.Loading()) }
            .catch { emit(Resource.Error("Impossible de lire les candidatures enregistrées sur le téléphone.")) }
}
