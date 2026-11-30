package com.postuli.app.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.postuli.app.data.data_sources.local.dao.DocumentDao
import com.postuli.app.data.data_sources.local.dao.DossierDao
import com.postuli.app.data.data_sources.local.entities.toDossierRequestDto
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.data_sources.remote.dto.toDocumentEntity
import com.postuli.app.data.data_sources.remote.dto.toDossierEntity
import com.postuli.app.domain.models.FormatFichier
import com.postuli.app.domain.models.SyncStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.util.concurrent.TimeUnit

/**
 * Envoie au serveur ce qui a été modifié sur le téléphone (section 4.4), même si l'app est fermée :
 * 1. le dossier PENDING (PUT /dossier) ; 2. les pièces supprimées (DELETE) ; 3. les pièces choisies (POST multipart) ;
 * 4. la file d'attente des candidatures (postuler, changer de statut), voir SynchronisationCandidatures.
 * - réussite → SYNCED ;
 * - refus du serveur (400, 422...) → FAILED avec son message : réessayer ne servirait à rien, l'étudiante doit corriger ;
 * - pas de réseau ou serveur en panne → Result.retry() : WorkManager relance plus tard (attente de plus en plus longue).
 * Il est lancé par planifier(), avec la contrainte « réseau disponible ».
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val api: PostuliApi,
    private val dossierDao: DossierDao,
    private val documentDao: DocumentDao,
    private val candidatures: SynchronisationCandidatures
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            envoyerDossier()
            envoyerSuppressions()
            envoyerPieces()
            // Le dossier part AVANT les candidatures : le serveur copie le dossier à jour dans chaque candidature (BF8)
            candidatures.envoyerOperationsEnAttente()?.let { etudiantId -> candidatures.relire(etudiantId) }
            Result.success()
        } catch (e: IOException) {
            Result.retry()
        } catch (e: HttpException) {
            // 401 : plus de session valide ; l'envoi repartira à la prochaine connexion (DossierRepository.preparerSession)
            if (e.code() == HttpURLConnection.HTTP_UNAUTHORIZED) Result.failure() else Result.retry()
        }
    }

    private suspend fun envoyerDossier() {
        val dossier = dossierDao.trouverDossier() ?: return
        if (dossier.syncStatus != SyncStatus.PENDING) return
        try {
            val reponse = api.putDossier(dossier.toDossierRequestDto())
            // La version de l'étudiante a été enregistrée : on garde celle du serveur (textes nettoyés, version + 1),
            // sauf si l'étudiante a encore modifié le dossier pendant l'envoi
            dossierDao.remplacerSiInchange(
                reponse.toDossierEntity(dossier.etudiantId, System.currentTimeMillis()),
                dossier.localUpdatedAt
            )
        } catch (e: HttpException) {
            if (!estRefusDefinitif(e)) throw e
            dossierDao.marquerRefuse(e.messageApi("Le serveur a refusé le dossier."), dossier.localUpdatedAt)
        }
    }

    private suspend fun envoyerSuppressions() {
        for (document in documentDao.trouverASupprimer()) {
            val serveurId = document.serveurId
            if (serveurId != null) {
                val reponse = api.supprimerDocument(serveurId)
                // 404 : déjà absente du serveur, le but est atteint
                if (!reponse.isSuccessful && reponse.code() != HttpURLConnection.HTTP_NOT_FOUND) throw HttpException(reponse)
            }
            documentDao.supprimerSiInchange(document.type, document.localUpdatedAt)
        }
    }

    private suspend fun envoyerPieces() {
        for (document in documentDao.trouverAEnvoyer()) {
            val fichier = document.cheminLocal?.let { File(it) }
            val format = fichier?.let { f -> FormatFichier.entries.firstOrNull { it.extension == f.extension } }
            if (fichier == null || !fichier.exists() || format == null) {
                documentDao.remplacerSiInchange(
                    document.copy(syncStatus = SyncStatus.FAILED, messageErreur = "Fichier introuvable sur le téléphone : choisis-le à nouveau."),
                    document.localUpdatedAt
                )
                continue
            }
            val partieType = document.type.toRequestBody("text/plain".toMediaType())
            val partieFichier = MultipartBody.Part.createFormData(
                "fichier",
                document.nomFichier,
                fichier.asRequestBody(format.typeMime.toMediaType())
            )
            try {
                val reponse = api.televerserDocument(partieType, partieFichier)
                documentDao.remplacerSiInchange(
                    reponse.toDocumentEntity(document.etudiantId, document.cheminLocal, document.localUpdatedAt),
                    document.localUpdatedAt
                )
            } catch (e: HttpException) {
                if (!estRefusDefinitif(e)) throw e
                documentDao.remplacerSiInchange(
                    document.copy(syncStatus = SyncStatus.FAILED, messageErreur = e.messageApi("Le serveur a refusé ce fichier.")),
                    document.localUpdatedAt
                )
            }
        }
    }

    /** 4xx sauf 401 : la demande elle-même est refusée (données invalides), la renvoyer donnerait le même refus. */
    private fun estRefusDefinitif(e: HttpException): Boolean =
        e.code() in 400..499 && e.code() != HttpURLConnection.HTTP_UNAUTHORIZED

    companion object {
        private const val NOM_TRAVAIL = "synchronisation_dossier"

        /**
         * Demande une synchronisation dès que le réseau est disponible. Une seule file pour toute l'app :
         * - un envoi en cours : APPEND_OR_REPLACE ajoute le nouveau après lui (une modification faite pendant un envoi repartira) ;
         * - un envoi qui attend son prochain essai après un échec (serveur injoignable) : REPLACE le relance tout de suite,
         *   au lieu d'attendre la fin de la pause (qui double à chaque échec, jusqu'à 5 h). Rien n'est perdu : chaque
         *   envoi repart de ce qui est PENDING dans Room.
         */
        suspend fun planifier(workManager: WorkManager) {
            val enPause = workManager.getWorkInfosForUniqueWorkFlow(NOM_TRAVAIL).first()
                .any { estEnPauseApresEchec(it.state, it.runAttemptCount) }
            val politique = if (enPause) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.APPEND_OR_REPLACE
            val requete = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            workManager.enqueueUniqueWork(NOM_TRAVAIL, politique, requete)
        }

        /** Vrai pour un envoi qui attend (ENQUEUED) après au moins un essai raté : on peut le remplacer sans rien couper. */
        fun estEnPauseApresEchec(etat: WorkInfo.State, essais: Int): Boolean =
            etat == WorkInfo.State.ENQUEUED && essais > 0

        /** Annule les envois prévus (déconnexion). */
        fun annuler(workManager: WorkManager) {
            workManager.cancelUniqueWork(NOM_TRAVAIL)
        }
    }
}
