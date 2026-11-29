package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.ValidationDossier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * Enregistre le dossier (BF3, BF4, BF6) : vérification avec les règles du serveur, puis écriture dans Room
 * en PENDING. Marche hors ligne : SyncWorker l'enverra dès que le réseau sera là.
 */
class SaveDossierUseCase @Inject constructor(
    private val repository: DossierRepository
) {
    operator fun invoke(dossier: Dossier): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        val erreurs = ValidationDossier.erreurs(dossier)
        if (erreurs.isNotEmpty()) {
            emit(Resource.Error("Corrige les champs signalés : ${erreurs.keys.joinToString { it.libelle }}."))
            return@flow
        }
        try {
            repository.enregistrerDossier(dossier)
            emit(Resource.Success(Unit))
        } catch (e: IllegalStateException) {
            emit(Resource.Error("Ton dossier n'a pas encore été téléchargé : connecte-toi à Internet puis réessaie."))
        }
    }
}
