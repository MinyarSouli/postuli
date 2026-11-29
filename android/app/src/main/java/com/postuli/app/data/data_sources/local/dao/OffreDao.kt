package com.postuli.app.data.data_sources.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.postuli.app.data.data_sources.local.entities.OffreEntity
import kotlinx.coroutines.flow.Flow

/**
 * Requêtes sur la table « offre ».
 * Les fonctions qui renvoient un Flow sont « vivantes » : Room réémet le résultat à chaque écriture dans la table.
 */
@Dao
interface OffreDao {

    /** Toutes les offres du cache, la date limite la plus proche d'abord (sans date limite à la fin). */
    @Query("SELECT * FROM offre ORDER BY dateLimite IS NULL, dateLimite, id")
    fun getOffres(): Flow<List<OffreEntity>>

    @Query("SELECT * FROM offre WHERE id = :offreId")
    fun getOffre(offreId: Long): Flow<OffreEntity?>

    /** Lecture unique (sans Flow), utilisée par le repository avant d'écrire. */
    @Query("SELECT * FROM offre WHERE id = :offreId")
    suspend fun trouverOffre(offreId: Long): OffreEntity?

    @Query("SELECT * FROM offre")
    suspend fun trouverOffres(): List<OffreEntity>

    /** Heure de la dernière mise à jour de la liste (null si le cache est vide). */
    @Query("SELECT MAX(lastFetchedAt) FROM offre")
    fun getDerniereMiseAJour(): Flow<Long?>

    /** Insère la ligne, ou la remplace si l'id existe déjà. */
    @Upsert
    suspend fun upsert(offre: OffreEntity)

    @Upsert
    suspend fun upsertAll(offres: List<OffreEntity>)

    @Query("DELETE FROM offre")
    suspend fun supprimerTout()

    @Query("DELETE FROM offre WHERE id = :offreId")
    suspend fun supprimer(offreId: Long)

    /**
     * Remplace tout le cache par la liste du serveur (le serveur gagne : une offre disparue du serveur
     * disparaît du téléphone). Dans une transaction : l'écran ne voit jamais la table vide entre les deux.
     */
    @Transaction
    suspend fun remplacerListe(offres: List<OffreEntity>) {
        supprimerTout()
        upsertAll(offres)
    }
}
