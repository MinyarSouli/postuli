package com.postuli.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Point de départ de l'application : Hilt y crée le conteneur de dépendances (comme CoinApplication dans Crypto).
 * Elle fournit aussi la configuration de WorkManager : la fabrique Hilt permet d'injecter l'API et les DAO
 * dans SyncWorker (l'initialisation automatique de WorkManager est retirée dans le manifeste).
 */
@HiltAndroidApp
class PostuliApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
