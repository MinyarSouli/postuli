package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.data.data_sources.local.entities.DocumentEntity
import com.postuli.app.domain.models.SyncStatus
import java.time.Instant

/** Métadonnées d'une pièce reçues du serveur (GET /dossier, POST /dossier/documents). */
data class DocumentDto(
    val id: Long,
    val type: String,
    val nomFichier: String,
    val taille: Long,
    val uploadedAt: String?
)

/**
 * Ligne de cache pour une pièce connue du serveur (SYNCED).
 * cheminLocal : la copie du fichier sur le téléphone s'il y en a une (pièce envoyée depuis ce téléphone), sinon null.
 */
fun DocumentDto.toDocumentEntity(etudiantId: Long, cheminLocal: String?, localUpdatedAt: Long): DocumentEntity {
    return DocumentEntity(
        type = type,
        etudiantId = etudiantId,
        serveurId = id,
        nomFichier = nomFichier,
        taille = taille,
        cheminLocal = cheminLocal,
        ajouteLe = uploadedAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() },
        syncStatus = SyncStatus.SYNCED,
        messageErreur = null,
        suppressionDemandee = false,
        localUpdatedAt = localUpdatedAt
    )
}
