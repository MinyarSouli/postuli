package com.postuli.app.data.data_sources.notification

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.postuli.app.data.repositories.NotificationRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Réception des notifications push FCM (phase 16). Ne sert que si Firebase est configuré
 * (app/google-services.json) ; sinon Android ne l'appelle jamais.
 * - onNewToken : le jeton du téléphone a changé → on l'envoie au serveur (POST /devices) ;
 * - onMessageReceived : un message arrive alors que l'app est ouverte → on l'affiche nous-mêmes.
 */
@AndroidEntryPoint
class PostuliMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var notificationRepository: NotificationRepository

    @Inject
    lateinit var notifications: NotificationsLocales

    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        portee.launch { runCatching { notificationRepository.enregistrerJeton(token) } }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val titre = message.notification?.title ?: message.data["titre"] ?: return
        val texte = message.notification?.body ?: message.data["corps"].orEmpty()
        notifications.messageRecu(message.data["type"], titre, texte)
    }

    override fun onDestroy() {
        portee.cancel()
        super.onDestroy()
    }
}
