package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.ServeurRepository
import com.postuli.app.domain.models.AdresseServeur
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/** Le serveur répond-il à cette adresse (GET /api/ping) ? Succès avec vrai ou faux. */
class TesterServeurUseCase @Inject constructor(
    private val repository: ServeurRepository
) {
    operator fun invoke(adresse: AdresseServeur): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading())
        emit(Resource.Success(repository.repond(adresse)))
    }
}
