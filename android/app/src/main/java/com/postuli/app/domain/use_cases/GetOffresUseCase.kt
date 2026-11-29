package com.postuli.app.domain.use_cases

import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.data_sources.remote.dto.toOffre
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.Offre
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/** Liste des offres selon les filtres (BF9), comme GetCoinsUseCase dans Crypto. */
class GetOffresUseCase @Inject constructor(
    private val repository: OffreRepository
) {
    operator fun invoke(filtres: FiltresOffres): Flow<Resource<List<Offre>>> = flow {
        try {
            emit(Resource.Loading())
            val offres = repository.getOffres(filtres).map { it.toOffre() }
            emit(Resource.Success(offres))
        } catch (e: HttpException) {
            emit(Resource.Error(e.messageApi("Impossible de charger les offres (erreur ${e.code()}).")))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
        }
    }
}
