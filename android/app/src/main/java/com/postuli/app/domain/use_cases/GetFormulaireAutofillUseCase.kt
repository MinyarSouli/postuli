package com.postuli.app.domain.use_cases

import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.toDossier
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.data_sources.remote.dto.toFormulaire
import com.postuli.app.data.repositories.AuthRepository
import com.postuli.app.data.repositories.AutofillRepository
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.data.repositories.ServeurRepository
import com.postuli.app.domain.models.FormulairePret
import com.postuli.app.domain.models.adresseJoignable
import com.postuli.app.domain.models.valeursPourFormulaire
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import java.net.HttpURLConnection
import javax.inject.Inject

/**
 * Prépare le pré-remplissage (BF24) : correspondance des champs du formulaire de l'établissement (serveur) +
 * dossier et compte de l'étudiante (cache du téléphone). L'étudiante vérifie ensuite et envoie elle-même.
 */
class GetFormulaireAutofillUseCase @Inject constructor(
    private val autofillRepository: AutofillRepository,
    private val dossierRepository: DossierRepository,
    private val authRepository: AuthRepository,
    private val serveurRepository: ServeurRepository
) {
    operator fun invoke(offreId: Long): Flow<Resource<FormulairePret>> = flow {
        emit(Resource.Loading())
        try {
            val formulaire = autofillRepository.getFormulaire(offreId).toFormulaire().let {
                // « localhost » du serveur → adresse du PC que le téléphone utilise en ce moment (correctif 04)
                it.copy(url = adresseJoignable(it.url, serveurRepository.observerAdresse().first().urlApi))
            }
            val dossier = dossierRepository.getDossier().first()?.toDossier()
            val etudiant = authRepository.getEtudiantConnecte().first()
            if (dossier == null || etudiant == null) {
                emit(Resource.Error("Ton dossier n'est pas encore sur le téléphone : ouvre l'onglet Dossier avec Internet."))
                return@flow
            }
            emit(Resource.Success(FormulairePret(formulaire, valeursPourFormulaire(formulaire, dossier, etudiant))))
        } catch (e: HttpException) {
            emit(
                Resource.Error(
                    if (e.code() == HttpURLConnection.HTTP_NOT_FOUND) {
                        "Pas de formulaire connu pour cet établissement : ouvre l'appel officiel depuis le détail de l'offre."
                    } else {
                        e.messageApi("Impossible de charger le formulaire (erreur ${e.code()}).")
                    }
                )
            )
        } catch (e: IOException) {
            emit(Resource.Error(Constants.MESSAGE_SERVEUR_INJOIGNABLE))
        }
    }
}
