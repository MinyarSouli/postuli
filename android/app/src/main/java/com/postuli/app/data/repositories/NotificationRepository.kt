package com.postuli.app.data.repositories

/**
 * Notifications push : enregistrement du jeton FCM du téléphone auprès du serveur (POST /devices).
 * Sans configuration Firebase (pas de google-services.json), il n'y a pas de jeton : rien n'est envoyé.
 */
interface NotificationRepository {
    /** Lit le jeton FCM du téléphone et l'envoie au serveur (à la connexion) ; ne fait rien sans Firebase. */
    suspend fun enregistrerAppareil()

    /** Envoie un jeton tout neuf donné par FCM (PostuliMessagingService.onNewToken). */
    suspend fun enregistrerJeton(jeton: String)
}
