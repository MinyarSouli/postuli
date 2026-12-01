package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.local.TokenStore
import com.postuli.app.data.data_sources.notification.NotificationsLocales
import com.postuli.app.domain.models.NouvelleOffre
import com.postuli.app.data.data_sources.notification.ServiceFcm
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.data_sources.remote.dto.DeviceRequestDto
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Envoi du jeton FCM au serveur, seulement si Firebase est configuré et qu'une étudiante est connectée. */
class NotificationRepositoryImpl @Inject constructor(
    private val api: PostuliApi,
    private val serviceFcm: ServiceFcm,
    private val tokenStore: TokenStore,
    private val notifications: NotificationsLocales
) : NotificationRepository {

    override fun notificationsAutorisees(): Boolean = notifications.autorisees()

    override fun notifierNouvellesOffres(offres: List<NouvelleOffre>) {
        notifications.nouvellesOffres(offres)
    }

    override suspend fun enregistrerAppareil() {
        serviceFcm.jeton()?.let { enregistrerJeton(it) }
    }

    override suspend fun enregistrerJeton(jeton: String) {
        if (tokenStore.etudiant.first() == null) return
        api.enregistrerAppareil(DeviceRequestDto(jeton))
    }
}
