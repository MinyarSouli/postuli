package com.postuli.app.data.data_sources.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.data.data_sources.local.entities.PendingOperationEntity
import kotlinx.coroutines.flow.Flow

/** Requêtes sur les tables « candidature » et « pending_operation » (la file d'attente des envois). */
@Dao
interface CandidatureDao {

    /** Mes candidatures, la date limite la plus proche d'abord (sans date limite à la fin), comme le serveur. */
    @Query("SELECT * FROM candidature ORDER BY dateLimite IS NULL, dateLimite, offreId")
    fun getCandidatures(): Flow<List<CandidatureEntity>>

    @Query("SELECT * FROM candidature")
    suspend fun trouverCandidatures(): List<CandidatureEntity>

    @Query("SELECT * FROM candidature WHERE offreId = :offreId")
    suspend fun trouverCandidature(offreId: Long): CandidatureEntity?

    /** Heure de la dernière lecture réussie sur le serveur (null si aucune candidature n'en vient). */
    @Query("SELECT MAX(lastFetchedAt) FROM candidature WHERE serveurId IS NOT NULL")
    fun getDerniereLecture(): Flow<Long?>

    @Query("SELECT MAX(lastFetchedAt) FROM candidature WHERE serveurId IS NOT NULL")
    suspend fun derniereLecture(): Long?

    @Upsert
    suspend fun upsert(candidature: CandidatureEntity)

    @Query("DELETE FROM candidature WHERE offreId = :offreId")
    suspend fun supprimer(offreId: Long)

    @Query("DELETE FROM candidature")
    suspend fun supprimerTout()

    @Query("DELETE FROM candidature WHERE etudiantId != :etudiantId")
    suspend fun supprimerAutresEtudiantes(etudiantId: Long)

    // --- File d'attente ---

    @Insert
    suspend fun ajouterOperation(operation: PendingOperationEntity)

    /** Les opérations à rejouer, dans l'ordre où l'étudiante les a faites. */
    @Query("SELECT * FROM pending_operation ORDER BY createdAt, id")
    suspend fun trouverOperations(): List<PendingOperationEntity>

    @Query("SELECT COUNT(*) FROM pending_operation")
    suspend fun nombreOperations(): Int

    @Query("DELETE FROM pending_operation WHERE id = :id")
    suspend fun supprimerOperation(id: Long)

    @Query("UPDATE pending_operation SET attempts = attempts + 1 WHERE id = :id")
    suspend fun compterEssai(id: Long)

    @Query("DELETE FROM pending_operation WHERE offreId = :offreId")
    suspend fun supprimerOperationsDe(offreId: Long)

    @Query("DELETE FROM pending_operation")
    suspend fun supprimerToutesOperations()

    @Query("DELETE FROM pending_operation WHERE etudiantId != :etudiantId")
    suspend fun supprimerOperationsAutresEtudiantes(etudiantId: Long)
}
