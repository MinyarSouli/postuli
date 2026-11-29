package com.postuli.app.data.data_sources.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.postuli.app.R
import com.postuli.app.domain.models.Candidature
import com.postuli.app.domain.models.Offre
import com.postuli.app.domain.models.RappelDateLimite

/**
 * Notifications affichées par le téléphone lui-même (BF22, BF23) : elles marchent sans FCM et sans réseau
 * pour les rappels. Trois canaux (l'étudiante peut couper chacun dans les réglages Android) :
 * nouvelles offres, dates limites, candidatures. Les messages FCM reçus (PostuliMessagingService) passent aussi ici.
 */
class NotificationsLocales(private val context: Context) {

    enum class Canal(val id: String, val nom: String, val description: String, val importance: Int) {
        OFFRES("offres", "Nouvelles offres", "Offres qui correspondent à tes préférences", NotificationManager.IMPORTANCE_DEFAULT),
        RAPPELS("rappels", "Dates limites", "Candidatures à envoyer avant la date limite", NotificationManager.IMPORTANCE_HIGH),
        CANDIDATURES("candidatures", "Candidatures", "Envois confirmés par l'établissement", NotificationManager.IMPORTANCE_DEFAULT)
    }

    /** À faire au démarrage de l'app (Android 8+ exige un canal pour chaque notification). */
    fun creerCanaux() {
        val gestionnaire = context.getSystemService(NotificationManager::class.java) ?: return
        Canal.entries.forEach { canal ->
            gestionnaire.createNotificationChannel(
                NotificationChannel(canal.id, canal.nom, canal.importance).apply { description = canal.description }
            )
        }
    }

    fun nouvellesOffres(offres: List<Offre>) {
        if (offres.isEmpty()) return
        val titre = if (offres.size == 1) "Nouvelle offre pour toi" else "${offres.size} nouvelles offres pour toi"
        val texte = offres.joinToString(" · ") { it.titre }
        afficher(Canal.OFFRES, ID_NOUVELLES_OFFRES, titre, "$texte. Ouvre l'app pour voir si tu es éligible.")
    }

    fun rappel(rappel: RappelDateLimite) {
        val titre = when (rappel.joursRestants) {
            0L -> "Dernier jour pour envoyer ta candidature"
            1L -> "Date limite demain"
            else -> "Date limite dans ${rappel.joursRestants} jours"
        }
        afficher(
            Canal.RAPPELS,
            ID_RAPPEL + rappel.candidature.offreId.toInt(),
            titre,
            "${rappel.candidature.offreTitre} : ta candidature est encore à envoyer."
        )
    }

    fun envoiConfirme(candidature: Candidature) {
        afficher(
            Canal.CANDIDATURES,
            ID_CONFIRMATION + candidature.offreId.toInt(),
            "Candidature envoyée",
            "${candidature.offreTitre} : l'établissement a confirmé la réception."
        )
    }

    /** Message push reçu de FCM ; type = NOUVELLE_OFFRE, RAPPEL_DATE_LIMITE ou ENVOI_CONFIRME (contrat du serveur). */
    fun messageRecu(type: String?, titre: String, texte: String) {
        val canal = when (type) {
            "RAPPEL_DATE_LIMITE" -> Canal.RAPPELS
            "ENVOI_CONFIRME" -> Canal.CANDIDATURES
            else -> Canal.OFFRES
        }
        afficher(canal, (titre + texte).hashCode(), titre, texte)
    }

    private fun afficher(canal: Canal, id: Int, titre: String, texte: String) {
        // Android 13+ : rien ne s'affiche sans l'autorisation POST_NOTIFICATIONS (demandée par MainActivity)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val ouvrirApp = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { intention ->
            PendingIntent.getActivity(context, 0, intention, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val notification = NotificationCompat.Builder(context, canal.id)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.postuli_bleu))
            .setContentTitle(titre)
            .setContentText(texte)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texte))
            .setContentIntent(ouvrirApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private companion object {
        const val ID_NOUVELLES_OFFRES = 1
        const val ID_RAPPEL = 100_000
        const val ID_CONFIRMATION = 200_000
    }
}
