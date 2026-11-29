package com.postuli.app.domain.use_cases

import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.repositories.CandidatureRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/** Relit mes candidatures sur le serveur (cache de plus de 6 h, ou [forcer]) ; relance la file d'attente. */
class RafraichirCandidaturesUseCase @Inject constructor(
    private val repository: CandidatureRepository
) {
    operator fun invoke(forcer: Boolean): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            repository.rafraichirCandidatures(forcer)
            emit(Resource.Success(Unit))
        } catch (e: HttpException) {
            emit(Resource.Error(e.messageApi("Impossible de mettre à jour les candidatures (erreur ${e.code()}).")))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
        }
    }
}
