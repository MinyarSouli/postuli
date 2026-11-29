package com.postuli.app.data.data_sources.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Reconnaissance de texte avec ML Kit (BF26), entièrement SUR le téléphone : le modèle latin est inclus dans l'app,
 * aucune image ne quitte le téléphone et aucun réseau n'est nécessaire. Renvoie le texte brut, ligne par ligne.
 */
class MlKitTextRecognizer(private val context: Context) {

    /** Texte lu sur l'image ([uri] : photo prise ou image choisie) ; IOException si l'image est illisible. */
    suspend fun lireTexte(uri: String): String {
        val image = try {
            InputImage.fromFilePath(context, Uri.parse(uri))
        } catch (e: IOException) {
            throw e
        } catch (e: IllegalArgumentException) {
            throw IOException("Image illisible", e)
        }
        val lecteur = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            suspendCancellableCoroutine { suite ->
                lecteur.process(image)
                    .addOnSuccessListener { resultat -> suite.resume(resultat.text) }
                    .addOnFailureListener { erreur -> suite.resumeWithException(IOException("Lecture impossible", erreur)) }
            }
        } finally {
            lecteur.close()
        }
    }
}
