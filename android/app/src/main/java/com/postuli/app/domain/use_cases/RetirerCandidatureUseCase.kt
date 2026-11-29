package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.CandidatureRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/** Retire une candidature que le serveur a refusé de créer (offre fermée entre-temps, par exemple). */
class RetirerCandidatureUseCase @Inject constructor(
    private val repository: CandidatureRepository
) {
    operator fun invoke(offreId: Long): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        repository.retirer(offreId)
        emit(Resource.Success(Unit))
    }
}
