package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.ReseauRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

/**
 * Suit le réseau du téléphone (aucun appel au serveur) : Success(true) avec un réseau, Success(false) sans.
 * Le Flow continue d'émettre à chaque changement, comme GetEtudiantConnecteUseCase.
 */
class ObserverReseauUseCase @Inject constructor(
    private val repository: ReseauRepository
) {
    operator fun invoke(): Flow<Resource<Boolean>> =
        repository.estConnecte()
            .map<Boolean, Resource<Boolean>> { Resource.Success(it) }
            .onStart { emit(Resource.Loading()) }
}
