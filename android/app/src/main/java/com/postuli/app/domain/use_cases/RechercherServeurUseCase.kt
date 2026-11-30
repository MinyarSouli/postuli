package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.ServeurRepository
import com.postuli.app.domain.models.AdresseServeur
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * « Rechercher le serveur » (correctif 04) : recherche forcée (même juste après un échec), puis l'adresse trouvée,
 * ou un message qui dit quoi vérifier.
 */
class RechercherServeurUseCase @Inject constructor(
    private val repository: ServeurRepository
) {
    operator fun invoke(): Flow<Resource<AdresseServeur>> = flow {
        emit(Resource.Loading())
        val trouvee = repository.rechercher(forcer = true)
        if (trouvee != null) {
            emit(Resource.Success(trouvee))
        } else {
            emit(Resource.Error(MESSAGE_INTROUVABLE))
        }
    }

    companion object {
        const val MESSAGE_INTROUVABLE = "Serveur introuvable. Vérifie que le backend est lancé et que le téléphone est " +
            "sur le même réseau que le PC (Wi-Fi ou partage de connexion), ou saisis l'adresse dans Paramètres serveur."
    }
}
