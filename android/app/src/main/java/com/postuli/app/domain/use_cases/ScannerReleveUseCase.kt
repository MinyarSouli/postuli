package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.repositories.OcrRepository
import com.postuli.app.domain.models.MoyennesReleve
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException
import javax.inject.Inject

/**
 * Scan d'un relevé (BF26) : ML Kit lit le texte de l'image sur le téléphone, puis ExtraireMoyennesUseCase y cherche
 * les moyennes L1, L2, L3. Rien n'est enregistré ici : l'écran de vérification propose les valeurs à l'étudiante.
 */
class ScannerReleveUseCase @Inject constructor(
    private val repository: OcrRepository,
    private val extraireMoyennes: ExtraireMoyennesUseCase
) {
    operator fun invoke(uri: String): Flow<Resource<MoyennesReleve>> = flow {
        emit(Resource.Loading())
        try {
            val moyennes = extraireMoyennes(repository.lireTexte(uri))
            if (moyennes.estVide) {
                emit(Resource.Error("Aucune moyenne trouvée sur cette image : essaie une photo plus nette, bien droite, ou saisis-les toi-même."))
            } else {
                emit(Resource.Success(moyennes))
            }
        } catch (e: IOException) {
            emit(Resource.Error("Impossible de lire cette image."))
        }
    }
}
