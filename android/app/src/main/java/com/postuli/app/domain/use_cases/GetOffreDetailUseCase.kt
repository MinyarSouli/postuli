package com.postuli.app.domain.use_cases

import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.data_sources.remote.dto.toOffreDetail
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.OffreDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/** Détail d'une offre (BF10), comme GetCoinDetailUseCase dans Crypto. */
class GetOffreDetailUseCase @Inject constructor(
    private val repository: OffreRepository
) {
    operator fun invoke(offreId: Long): Flow<Resource<OffreDetail>> = flow {
        try {
            emit(Resource.Loading())
            val offreDetail = repository.getOffreById(offreId).toOffreDetail()
            emit(Resource.Success(offreDetail))
        } catch (e: HttpException) {
            emit(Resource.Error(e.messageApi("Impossible de charger l'offre (erreur ${e.code()}).")))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
        }
    }
}
