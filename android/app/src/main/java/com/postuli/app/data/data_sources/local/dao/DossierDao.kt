package com.postuli.app.data.data_sources.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.postuli.app.data.data_sources.local.entities.DossierEntity
import kotlinx.coroutines.flow.Flow

/** Requêtes sur la table « dossier » (une seule ligne : le dossier de l'étudiante connectée). */
@Dao
interface DossierDao {

    @Query("SELECT * FROM dossier LIMIT 1")
    fun getDossier(): Flow<DossierEntity?>

    @Query("SELECT * FROM dossier LIMIT 1")
    suspend fun trouverDossier(): DossierEntity?

    @Upsert
    suspend fun upsert(dossier: DossierEntity)

    /** Note l'heure d'une lecture réussie sur le serveur, sans toucher aux champs (dossier PENDING gardé). */
    @Query("UPDATE dossier SET lastFetchedAt = :maintenant")
    suspend fun marquerLu(maintenant: Long)

    /** Envoi refusé par le serveur : FAILED avec son message, si l'étudiante n'a rien modifié depuis l'envoi. */
    @Query("UPDATE dossier SET syncStatus = 'FAILED', messageErreur = :message WHERE localUpdatedAt = :localUpdatedAtEnvoye")
    suspend fun marquerRefuse(message: String, localUpdatedAtEnvoye: Long)

    /**
     * Remplace le dossier par la réponse du serveur, SEULEMENT si l'étudiante ne l'a pas modifié pendant l'envoi
     * (même localUpdatedAt qu'au départ). Sinon, la version locale plus récente reste PENDING et repartira.
     */
    @Transaction
    suspend fun remplacerSiInchange(nouveau: DossierEntity, localUpdatedAtEnvoye: Long): Boolean {
        if (trouverDossier()?.localUpdatedAt != localUpdatedAtEnvoye) return false
        upsert(nouveau)
        return true
    }

    @Query("DELETE FROM dossier")
    suspend fun supprimerTout()

    /** Efface le dossier d'une autre étudiante (connexion avec un autre compte sur le même téléphone). */
    @Query("DELETE FROM dossier WHERE etudiantId != :etudiantId")
    suspend fun supprimerAutresEtudiantes(etudiantId: Long)
}
