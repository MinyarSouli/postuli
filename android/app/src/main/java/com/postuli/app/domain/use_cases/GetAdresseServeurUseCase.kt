package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.ServeurRepository
import com.postuli.app.domain.models.AdresseServeur
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

/** L'adresse du serveur utilisée maintenant, et chacun de ses changements (écran Paramètres serveur). */
class GetAdresseServeurUseCase @Inject constructor(
    private val repository: ServeurRepository
) {
    operator fun invoke(): Flow<Resource<AdresseServeur>> =
        repository.observerAdresse()
            .map<AdresseServeur, Resource<AdresseServeur>> { Resource.Success(it) }
            .onStart { emit(Resource.Loading()) }
}
