package com.postuli.app.domain.models

import java.time.Instant

/** Une pièce du dossier (BF5), telle que le téléphone la connaît. */
data class Document(
    val type: TypeDocument,
    val nomFichier: String,
    val taille: Long,
    val syncStatus: SyncStatus,
    /** Message du serveur si le fichier a été refusé (syncStatus = FAILED). */
    val messageErreur: String?,
    /** Moment où la pièce a été choisie sur le téléphone, ou reçue par le serveur. */
    val ajouteLe: Instant?,
    /** Vrai si une copie du fichier est dans le stockage de l'app (faux pour une pièce venue d'un autre téléphone). */
    val surLeTelephone: Boolean
)
