package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.ServeurRepository
import com.postuli.app.domain.models.AdresseServeur
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * Adresse saisie à la main dans Paramètres serveur (correctif 04), ex. « 127.0.0.1:8080 » avec un câble USB.
 * Elle n'est enregistrée que si le serveur Postuli y répond.
 */
class DefinirAdresseServeurUseCase @Inject constructor(
    private val repository: ServeurRepository
) {
    operator fun invoke(saisie: String): Flow<Resource<AdresseServeur>> = flow {
        emit(Resource.Loading())
        val adresse = AdresseServeur.lire(saisie)
        when {
            adresse == null -> emit(Resource.Error("Adresse invalide. Exemples : 192.168.1.111:8080 ou 127.0.0.1:8080."))
            repository.definir(adresse) -> emit(Resource.Success(adresse))
            else -> emit(Resource.Error("Aucun serveur Postuli ne répond à ${adresse.texte}. Vérifie que le backend " +
                "est lancé (et, avec un câble USB, la commande adb reverse tcp:8080 tcp:8080)."))
        }
    }
}
