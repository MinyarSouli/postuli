package com.postuli.app.domain.use_cases

import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.repositories.AuthRepository
import com.postuli.app.domain.models.Etudiant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/** Connexion avec email et mot de passe (BF2) ; la session est enregistrée par le repository. */
class SeConnecterUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke(email: String, motDePasse: String): Flow<Resource<Etudiant>> = flow {
        try {
            emit(Resource.Loading())
            val etudiant = repository.seConnecter(email, motDePasse)
            emit(Resource.Success(etudiant))
        } catch (e: HttpException) {
            emit(Resource.Error(e.messageApi("La connexion a échoué (erreur ${e.code()}).")))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
        }
    }
}
