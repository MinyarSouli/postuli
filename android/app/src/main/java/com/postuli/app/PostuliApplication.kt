package com.postuli.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import com.postuli.app.data.data_sources.notification.NotificationsLocales
import com.postuli.app.data.repositories.ServeurRepository
import com.postuli.app.data.sync.VerificationWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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

    @Inject
    lateinit var serveurRepository: ServeurRepository

    /** Travaux de l'application qui ne dépendent d'aucun écran (recherche du serveur au lancement). */
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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
        // Correctif 04 (debug) : la dernière adresse du serveur est essayée ; si elle ne répond pas, le serveur est
        // cherché sur le réseau (mDNS, puis balayage). En release, rechercher() ne fait rien.
        if (BuildConfig.DEBUG) {
            portee.launch { serveurRepository.rechercher(forcer = false) }
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
