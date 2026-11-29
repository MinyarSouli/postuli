package com.postuli.app.domain.use_cases

import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.repositories.AutofillRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/**
 * Envoi automatique (BF25) : le serveur remplit et envoie lui-même le formulaire, UNIQUEMENT sur le faux site
 * (il refuse tout autre site). Demande le réseau ; le statut « Envoyée · confirmée » vient du serveur.
 */
class EnvoyerAutomatiquementUseCase @Inject constructor(
    private val repository: AutofillRepository
) {
    operator fun invoke(offreId: Long): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        try {
            repository.envoyerAutomatiquement(offreId)
            emit(Resource.Success(Unit))
        } catch (e: IllegalStateException) {
            emit(Resource.Error(e.message ?: "Envoi automatique impossible."))
        } catch (e: HttpException) {
            emit(Resource.Error(e.messageApi("Envoi automatique impossible (erreur ${e.code()}).")))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
        }
    }
}
