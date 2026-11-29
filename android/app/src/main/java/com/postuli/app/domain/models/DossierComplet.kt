package com.postuli.app.domain.models

/**
 * Ce que l'onglet Dossier affiche, lu dans le cache du téléphone.
 * dossier = null tant que le dossier n'a jamais été téléchargé (on n'autorise pas à le modifier avant :
 * l'envoi écraserait la version du serveur avec un dossier vide).
 */
data class DossierComplet(
    val dossier: Dossier?,
    val documents: List<Document>,
    val completude: Completude?
)
