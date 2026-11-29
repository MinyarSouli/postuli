package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.domain.models.TypeDocument
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/** Retire une pièce du dossier ; si le serveur l'a déjà, SyncWorker lui enverra la suppression. */
class SupprimerDocumentUseCase @Inject constructor(
    private val repository: DossierRepository
) {
    operator fun invoke(type: TypeDocument): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        repository.supprimerDocument(type)
        emit(Resource.Success(Unit))
    }
}
