package com.postuli.app.data.data_sources.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.postuli.app.data.data_sources.local.dao.DocumentDao
import com.postuli.app.data.data_sources.local.dao.DossierDao
import com.postuli.app.data.data_sources.local.dao.OffreDao
import com.postuli.app.data.data_sources.local.entities.DocumentEntity
import com.postuli.app.data.data_sources.local.entities.DossierEntity
import com.postuli.app.data.data_sources.local.entities.OffreEntity

/**
 * Base Room de l'app (comme CoinLocalDB dans Crypto, mais remplie) : copie locale des données
 * de l'étudiante connectée.
 * - version 1 (phase 10) : offres ;
 * - version 2 (phase 11) : + dossier et pièces. Le passage 1 → 2 reconstruit la base (voir AppModule) :
 *   la version 1 ne contenait que le cache des offres, retéléchargé ensuite.
 */
@Database(
    entities = [OffreEntity::class, DossierEntity::class, DocumentEntity::class],
    version = 2,
    exportSchema = false
)
abstract class PostuliLocalDB : RoomDatabase() {
    abstract val offreDao: OffreDao
    abstract val dossierDao: DossierDao
    abstract val documentDao: DocumentDao

    companion object {
        const val NOM = "postuli.db"
    }
}
