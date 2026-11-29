package com.postuli.app.data.repositories

/** Lecture du texte d'une image de relevé de notes, sur le téléphone (BF26). */
interface OcrRepository {
    /** Texte lu sur l'image ; IOException si l'image ne peut pas être lue. */
    suspend fun lireTexte(uri: String): String
}
