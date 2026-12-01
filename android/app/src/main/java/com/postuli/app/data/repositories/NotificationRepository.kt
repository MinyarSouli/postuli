package com.postuli.app.data.repositories

import com.postuli.app.domain.models.NouvelleOffre

/**
 * Notifications push : enregistrement du jeton FCM du téléphone auprès du serveur (POST /devices).
 * Sans configuration Firebase (pas de google-services.json), il n'y a pas de jeton : rien n'est envoyé.
 * Notifications locales des nouvelles offres (correctif 03), affichées par le téléphone lui-même.
 */
interface NotificationRepository {
    /** Vrai si les notifications de l'app peuvent s'afficher sur ce téléphone (correctif 07). */
    fun notificationsAutorisees(): Boolean

    /** Affiche « Nouvelle offre pour toi », avec l'éligibilité de chaque offre ; ne fait rien si la liste est vide. */
    fun notifierNouvellesOffres(offres: List<NouvelleOffre>)

    /** Lit le jeton FCM du téléphone et l'envoie au serveur (à la connexion) ; ne fait rien sans Firebase. */
    suspend fun enregistrerAppareil()

    /** Envoie un jeton tout neuf donné par FCM (PostuliMessagingService.onNewToken). */
    suspend fun enregistrerJeton(jeton: String)
}
