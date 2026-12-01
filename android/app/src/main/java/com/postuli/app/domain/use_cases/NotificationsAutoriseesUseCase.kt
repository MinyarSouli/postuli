package com.postuli.app.domain.use_cases

import com.postuli.app.data.repositories.NotificationRepository
import javax.inject.Inject

/**
 * Les notifications de l'app peuvent-elles s'afficher ? (correctif 07, ligne « Notifications » du Profil).
 * Simple lecture de l'état du téléphone, sans attente : renvoie directement le résultat (comme les calculs du juge).
 */
class NotificationsAutoriseesUseCase @Inject constructor(
    private val repository: NotificationRepository
) {
    operator fun invoke(): Boolean = repository.notificationsAutorisees()
}
