package com.postuli.app.data.data_sources.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.postuli.app.domain.models.Document
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.TypeDocument
import java.time.Instant

/**
 * Une pièce du dossier dans le cache Room (section 6.2) : une ligne par type de pièce
 * (le serveur ne garde qu'un document par type, le nouveau remplace l'ancien).
 * - serveurId : id donné par le serveur ; null tant que la pièce n'a pas été envoyée.
 * - cheminLocal : copie du fichier dans le stockage de l'app ; null si la pièce vient d'un autre téléphone.
 * - suppressionDemandee : l'étudiante a supprimé la pièce ; SyncWorker enverra DELETE puis effacera la ligne.
 */
@Entity(tableName = "document")
data class DocumentEntity(
    @PrimaryKey val type: String,
    val etudiantId: Long,
    val serveurId: Long?,
    val nomFichier: String,
    val taille: Long,
    val cheminLocal: String?,
    /** Heure (millisecondes) du choix sur le téléphone ou de la réception par le serveur. */
    val ajouteLe: Long?,
    val syncStatus: SyncStatus,
    val messageErreur: String?,
    val suppressionDemandee: Boolean,
    /** Heure (millisecondes) de la dernière modification sur le téléphone (voir DossierEntity). */
    val localUpdatedAt: Long
)

/** La pièce telle que l'écran l'affiche, ou null si son type est inconnu de l'app. */
fun DocumentEntity.toDocument(): Document? {
    val typeDocument = TypeDocument.depuis(type) ?: return null
    return Document(
        type = typeDocument,
        nomFichier = nomFichier,
        taille = taille,
        syncStatus = syncStatus,
        messageErreur = messageErreur,
        ajouteLe = ajouteLe?.let { Instant.ofEpochMilli(it) },
        surLeTelephone = cheminLocal != null
    )
}
