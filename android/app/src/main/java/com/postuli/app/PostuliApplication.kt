package com.postuli.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import com.postuli.app.data.data_sources.notification.NotificationsLocales
import com.postuli.app.data.sync.VerificationWorker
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

    @Inject
    lateinit var notifications: NotificationsLocales

    override fun onCreate() {
        super.onCreate()
        // Phase 16 : canaux des notifications, et vérification périodique (nouvelles offres, envois confirmés,
        // rappels de date limite) qui remplace les notifications push tant que FCM n'est pas configuré
        notifications.creerCanaux()
        val workManager = WorkManager.getInstance(this)
        VerificationWorker.planifier(workManager)
        // Hors ligne (correctif 02) : à chaque démarrage, complète le cache et relance les envois en attente
        // dès qu'un réseau est là (sans session, le passage ne fait rien)
        VerificationWorker.lancerMaintenant(workManager)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
