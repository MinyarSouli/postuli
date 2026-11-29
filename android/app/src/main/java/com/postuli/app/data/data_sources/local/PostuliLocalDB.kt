package com.postuli.app.data.data_sources.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.postuli.app.data.data_sources.local.dao.OffreDao
import com.postuli.app.data.data_sources.local.entities.OffreEntity

/**
 * Base Room de l'app (comme CoinLocalDB dans Crypto, mais remplie) : copie locale des données
 * de l'étudiante connectée. Phase 10 : les offres ; le dossier et les candidatures arriveront ensuite.
 */
@Database(entities = [OffreEntity::class], version = 1, exportSchema = false)
abstract class PostuliLocalDB : RoomDatabase() {
    abstract val offreDao: OffreDao

    companion object {
        const val NOM = "postuli.db"
    }
}
