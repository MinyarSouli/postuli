package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException
import javax.inject.Inject

/** Déconnexion (BF2) : efface la session du téléphone. Le jeton n'est plus envoyé au serveur. */
class SeDeconnecterUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke(): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            repository.seDeconnecter()
            emit(Resource.Success(Unit))
        } catch (e: IOException) {
            emit(Resource.Error("Impossible d'effacer la session sur le téléphone."))
        }
    }
}
