package com.postuli.app.data.data_sources.notification

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Accès au jeton FCM du téléphone. Firebase n'est configuré que si app/google-services.json était présent à la
 * compilation (plugin Google Services) : sinon FirebaseApp n'existe pas, et l'app fonctionne sans push.
 */
class ServiceFcm(private val context: Context) {

    val estDisponible: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    /** Le jeton FCM, ou null si Firebase n'est pas configuré ou si le jeton n'a pas pu être obtenu. */
    suspend fun jeton(): String? {
        if (!estDisponible) return null
        return suspendCancellableCoroutine { suite ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { tache ->
                suite.resume(if (tache.isSuccessful) tache.result else null)
            }
        }
    }
}
