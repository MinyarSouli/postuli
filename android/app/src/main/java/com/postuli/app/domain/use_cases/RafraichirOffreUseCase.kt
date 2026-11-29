package com.postuli.app.domain.use_cases

import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.repositories.OffreRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/** Remet à jour le détail d'une offre dans le cache (détail absent, plus de 6 h, ou [forcer]). */
class RafraichirOffreUseCase @Inject constructor(
    private val repository: OffreRepository
) {
    operator fun invoke(offreId: Long, forcer: Boolean): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            repository.rafraichirOffre(offreId, forcer)
            emit(Resource.Success(Unit))
        } catch (e: HttpException) {
            emit(Resource.Error(e.messageApi("Impossible de mettre à jour l'offre (erreur ${e.code()}).")))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
        }
    }
}
