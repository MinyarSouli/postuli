package com.postuli.app.data.data_sources.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.postuli.app.data.data_sources.local.dao.CandidatureDao
import com.postuli.app.data.data_sources.local.dao.DocumentDao
import com.postuli.app.data.data_sources.local.dao.DossierDao
import com.postuli.app.data.data_sources.local.dao.OffreDao
import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.data.data_sources.local.entities.DocumentEntity
import com.postuli.app.data.data_sources.local.entities.DossierEntity
import com.postuli.app.data.data_sources.local.entities.OffreEntity
import com.postuli.app.data.data_sources.local.entities.PendingOperationEntity

/**
 * Base Room de l'app (comme CoinLocalDB dans Crypto, mais remplie) : copie locale des données
 * de l'étudiante connectée.
 * - version 1 (phase 10) : offres ;
 * - version 2 (phase 11) : + dossier et pièces. Le passage 1 → 2 reconstruit la base (voir AppModule) :
 *   la version 1 ne contenait que le cache des offres, retéléchargé ensuite ;
 * - version 3 (phase 13) : + candidatures et file d'attente. Migration AUTOMATIQUE 2 → 3 (ajout de tables) :
 *   le dossier et les pièces pas encore envoyés sont gardés. Les schémas sont dans app/schemas/ ;
 * - version 4 (correctif 06) : + ville de l'offre, numéro de dossier et date de décision des candidatures.
 *   Migration AUTOMATIQUE 3 → 4 (ajout de colonnes facultatives) : rien n'est perdu.
 */
@Database(
    entities = [
        OffreEntity::class,
        DossierEntity::class,
        DocumentEntity::class,
        CandidatureEntity::class,
        PendingOperationEntity::class
    ],
    version = 4,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4)]
)
abstract class PostuliLocalDB : RoomDatabase() {
    abstract val offreDao: OffreDao
    abstract val dossierDao: DossierDao
    abstract val documentDao: DocumentDao
    abstract val candidatureDao: CandidatureDao

    companion object {
        const val NOM = "postuli.db"
    }
}
