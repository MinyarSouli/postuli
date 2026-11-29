package com.postuli.app.domain.use_cases

import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.repositories.DossierRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/**
 * Relit le dossier sur le serveur (cache de plus de 6 h, ou [forcer]) et relance l'envoi de ce qui attend.
 * Une modification pas encore envoyée n'est jamais écrasée (la version de l'étudiante gagne).
 */
class RafraichirDossierUseCase @Inject constructor(
    private val repository: DossierRepository
) {
    operator fun invoke(forcer: Boolean): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            repository.rafraichirDossier(forcer)
            emit(Resource.Success(Unit))
        } catch (e: HttpException) {
            emit(Resource.Error(e.messageApi("Impossible de mettre à jour le dossier (erreur ${e.code()}).")))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
        }
    }
}
