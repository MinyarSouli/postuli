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

/** Création du compte (BF1) ; l'étudiante est connectée directement après l'inscription. */
class SInscrireUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke(
        nom: String,
        prenom: String,
        email: String,
        motDePasse: String
    ): Flow<Resource<Etudiant>> = flow {
        try {
            emit(Resource.Loading())
            val etudiant = repository.sInscrire(nom, prenom, email, motDePasse)
            emit(Resource.Success(etudiant))
        } catch (e: HttpException) {
            emit(Resource.Error(e.messageApi("L'inscription a échoué (erreur ${e.code()}).")))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
        }
    }
}
