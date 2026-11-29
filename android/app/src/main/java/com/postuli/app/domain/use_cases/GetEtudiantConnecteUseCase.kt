package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.AuthRepository
import com.postuli.app.domain.models.Etudiant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

/**
 * L'étudiante connectée, lue sur le téléphone (aucun appel réseau) : Success(null) s'il n'y a pas de session.
 * Le Flow continue d'émettre à chaque changement (connexion, déconnexion).
 */
class GetEtudiantConnecteUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke(): Flow<Resource<Etudiant?>> =
        repository.getEtudiantConnecte()
            .map<Etudiant?, Resource<Etudiant?>> { Resource.Success(it) }
            .onStart { emit(Resource.Loading()) }
}
