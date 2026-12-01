package com.postuli.app.data.data_sources.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * File d'attente des envois hors ligne (section 6.2) : une ligne par action à rejouer sur le serveur,
 * dans l'ordre de création, par SyncWorker.
 * - type : POSTULER (payload = CandidatureRequestDto en JSON) ou CHANGER_STATUT (payload = {offreId, statut}) ;
 * - attempts : nombre d'essais déjà faits (affiché dans les journaux, utile au débogage).
 */
@Entity(tableName = "pending_operation")
data class PendingOperationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val etudiantId: Long,
    val type: String,
    val offreId: Long,
    val payload: String,
    val createdAt: Long,
    val attempts: Int = 0
) {
    companion object {
        const val POSTULER = "POSTULER"
        const val CHANGER_STATUT = "CHANGER_STATUT"
    }
}

/** Contenu d'une opération CHANGER_STATUT. */
data class ChangementStatut(
    val offreId: Long,
    val statut: String,
    /** Numéro de dossier lu sur la confirmation du site (correctif 07) ; absent des opérations plus anciennes. */
    val numeroDossier: String? = null
)
