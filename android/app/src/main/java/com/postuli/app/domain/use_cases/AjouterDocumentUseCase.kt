package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.domain.models.TypeDocument
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException
import javax.inject.Inject

/**
 * Ajoute (ou remplace) une pièce du dossier (BF5). Mêmes règles que le serveur, vérifiées sur le téléphone :
 * 5 Mo maximum, et format reconnu par la signature du fichier (PDF ; JPEG ou PNG pour la photo ; les trois pour la CIN).
 * Le fichier est copié dans le stockage de l'app, puis SyncWorker le téléverse.
 */
class AjouterDocumentUseCase @Inject constructor(
    private val repository: DossierRepository
) {
    operator fun invoke(type: TypeDocument, uri: String): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        try {
            val fichier = repository.lireFichier(uri)
            val format = fichier.format
            when {
                fichier.taille <= 0 -> emit(Resource.Error("Le fichier est vide."))
                fichier.taille > TypeDocument.TAILLE_MAX_OCTETS -> emit(Resource.Error("Le fichier dépasse 5 Mo."))
                format == null || format !in type.formats ->
                    emit(Resource.Error("${type.libelle} : format accepté ${type.formatsAcceptes}."))
                else -> {
                    repository.ajouterDocument(type, uri, fichier)
                    emit(Resource.Success(Unit))
                }
            }
        } catch (e: IOException) {
            emit(Resource.Error("Impossible de lire ce fichier sur le téléphone."))
        } catch (e: IllegalStateException) {
            emit(Resource.Error("Ton dossier n'a pas encore été téléchargé : connecte-toi à Internet puis réessaie."))
        } catch (e: SecurityException) {
            emit(Resource.Error("L'accès à ce fichier a été refusé."))
        }
    }
}
