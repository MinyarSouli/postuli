package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.ocr.MlKitTextRecognizer
import javax.inject.Inject

/** OCR par ML Kit (même paire interface / implémentation que les autres repositories). */
class OcrRepositoryImpl @Inject constructor(
    private val lecteur: MlKitTextRecognizer
) : OcrRepository {

    override suspend fun lireTexte(uri: String): String = lecteur.lireTexte(uri)
}
