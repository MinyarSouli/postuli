package com.postuli.app.domain.models

/** Ce que le téléphone sait d'un fichier choisi par l'étudiante, avant de l'ajouter au dossier. */
data class FichierChoisi(
    val nom: String,
    val taille: Long,
    /** Format reconnu par la signature du fichier ; null si ce n'est ni un PDF, ni un JPEG, ni un PNG. */
    val format: FormatFichier?
)
