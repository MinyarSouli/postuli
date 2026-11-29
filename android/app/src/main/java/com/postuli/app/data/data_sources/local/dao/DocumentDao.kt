package com.postuli.app.data.data_sources.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.postuli.app.data.data_sources.local.entities.DocumentEntity
import kotlinx.coroutines.flow.Flow

/** Requêtes sur la table « document » (une ligne par type de pièce). */
@Dao
interface DocumentDao {

    /** Les pièces à afficher : celles que l'étudiante n'a pas supprimées. */
    @Query("SELECT * FROM document WHERE suppressionDemandee = 0")
    fun getDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM document")
    suspend fun trouverDocuments(): List<DocumentEntity>

    @Query("SELECT * FROM document WHERE type = :type")
    suspend fun trouverDocument(type: String): DocumentEntity?

    /** Pièces dont la suppression doit être envoyée au serveur. */
    @Query("SELECT * FROM document WHERE suppressionDemandee = 1")
    suspend fun trouverASupprimer(): List<DocumentEntity>

    /** Pièces choisies sur le téléphone et pas encore téléversées. */
    @Query("SELECT * FROM document WHERE syncStatus = 'PENDING' AND suppressionDemandee = 0")
    suspend fun trouverAEnvoyer(): List<DocumentEntity>

    @Upsert
    suspend fun upsert(document: DocumentEntity)

    @Query("DELETE FROM document WHERE type = :type")
    suspend fun supprimer(type: String)

    /** Même principe que DossierDao.remplacerSiInchange : on n'écrase pas une pièce changée pendant l'envoi. */
    @Transaction
    suspend fun remplacerSiInchange(nouveau: DocumentEntity, localUpdatedAtEnvoye: Long): Boolean {
        if (trouverDocument(nouveau.type)?.localUpdatedAt != localUpdatedAtEnvoye) return false
        upsert(nouveau)
        return true
    }

    /** Supprime la ligne si l'étudiante ne l'a pas remplacée entre-temps par une nouvelle pièce. */
    @Query("DELETE FROM document WHERE type = :type AND localUpdatedAt = :localUpdatedAtEnvoye")
    suspend fun supprimerSiInchange(type: String, localUpdatedAtEnvoye: Long): Int

    @Query("DELETE FROM document")
    suspend fun supprimerTout()

    @Query("SELECT * FROM document WHERE etudiantId != :etudiantId")
    suspend fun trouverAutresEtudiantes(etudiantId: Long): List<DocumentEntity>

    @Query("DELETE FROM document WHERE etudiantId != :etudiantId")
    suspend fun supprimerAutresEtudiantes(etudiantId: Long)
}
