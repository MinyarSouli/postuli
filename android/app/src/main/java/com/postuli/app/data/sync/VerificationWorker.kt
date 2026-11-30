package com.postuli.app.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.postuli.app.data.data_sources.local.RappelsStore
import com.postuli.app.data.data_sources.local.TokenStore
import com.postuli.app.data.data_sources.local.dao.CandidatureDao
import com.postuli.app.data.data_sources.local.entities.toCandidature
import com.postuli.app.data.data_sources.notification.NotificationsLocales
import com.postuli.app.data.repositories.CandidatureRepository
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.rappelsDus
import com.postuli.app.domain.use_cases.VerifierNouvellesOffresUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Vérification périodique (toutes les 15 minutes, le minimum permis par Android), qui fait le travail des
 * notifications SANS FCM quand l'app est fermée (phase 16) ; l'app ouverte vérifie en plus toutes les 30 secondes
 * (correctif 03, MainViewModel) avec le même use case :
 * 1. nouvelles offres (VerifierNouvellesOffresUseCase) : relit la liste sur le serveur (même si le cache a moins
 *    de 6 h) ; les offres jamais signalées, ouvertes, conformes aux préférences et pas « Non éligible » selon le juge
 *    font l'objet d'une notification ;
 * 2. candidatures : relit les statuts (un envoi confirmé est notifié par SynchronisationCandidatures, BF23) ;
 * 3. rappels J − 3 et J − 1 des candidatures à envoyer (BF23) : calculés sur le téléphone, donc même hors ligne,
 *    chacun montré une seule fois (RappelsStore).
 * Sans réseau, les étapes 1 et 2 sont simplement sautées : le prochain passage les fera.
 *
 * Hors ligne (correctif 02) : chaque passage télécharge aussi le dossier s'il est absent ou a plus de 6 h, et
 * relance les envois en attente (SyncWorker). Un passage IMMÉDIAT (lancerMaintenant) a lieu à la connexion et à
 * chaque démarrage de l'app : il remplit le cache en respectant la règle des 6 h, pour que tout marche ensuite
 * sans réseau, même un onglet jamais ouvert.
 */
@HiltWorker
class VerificationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val tokenStore: TokenStore,
    private val offreRepository: OffreRepository,
    private val candidatureRepository: CandidatureRepository,
    private val dossierRepository: DossierRepository,
    private val verifierNouvellesOffres: VerifierNouvellesOffresUseCase,
    private val candidatureDao: CandidatureDao,
    private val rappelsStore: RappelsStore,
    private val notifications: NotificationsLocales
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (tokenStore.etudiant.first() == null) return Result.success()
        val immediat = inputData.getBoolean(CLE_IMMEDIAT, false)
        // Le dossier d'abord : le juge et les préférences des notifications en ont besoin ; s'il attend un envoi,
        // rafraichirDossier relance SyncWorker sans écraser la version de l'étudiante
        horsLigneToleree { dossierRepository.rafraichirDossier(forcer = false) }
        if (immediat) {
            // Passage immédiat : remplit le cache en respectant la règle des 6 h (sauf détails manquants) ;
            // les nouvelles offres seront signalées par la vérification suivante (30 s si l'app est ouverte)
            horsLigneToleree { offreRepository.rafraichirOffres(forcer = false) }
        } else {
            // Passage périodique : la liste est toujours relue ; une erreur réseau donne Resource.Error, sans planter
            verifierNouvellesOffres().last()
        }
        // rafraichirCandidatures relance aussi SyncWorker si des candidatures attendent leur envoi
        horsLigneToleree { candidatureRepository.rafraichirCandidatures(forcer = !immediat) }
        signalerDatesLimites()
        return Result.success()
    }

    private suspend fun signalerDatesLimites() {
        val candidatures = candidatureDao.trouverCandidatures().map { it.toCandidature() }
        for (rappel in rappelsDus(candidatures)) {
            val cle = "${rappel.candidature.offreId}:J-${rappel.palier}"
            if (rappelsStore.dejaEnvoye(cle)) continue
            notifications.rappel(rappel)
            rappelsStore.marquerEnvoye(cle)
        }
    }

    /** Exécute l'étape ; renvoie faux (sans planter) si le serveur est injoignable ou répond une erreur. */
    private suspend fun horsLigneToleree(etape: suspend () -> Unit): Boolean = try {
        etape()
        true
    } catch (e: IOException) {
        false
    } catch (e: HttpException) {
        false
    }

    companion object {
        private const val NOM_TRAVAIL = "verification_periodique"
        private const val NOM_TRAVAIL_IMMEDIAT = "verification_immediate"
        private const val CLE_IMMEDIAT = "immediat"

        /**
         * Planifie la vérification toutes les 15 minutes ; UPDATE : une vérification déjà planifiée prend la nouvelle
         * période (un téléphone qui avait l'ancienne, 6 h, passe à 15 minutes sans réinstaller l'app).
         */
        fun planifier(workManager: WorkManager) {
            val requete = PeriodicWorkRequestBuilder<VerificationWorker>(15, TimeUnit.MINUTES).build()
            workManager.enqueueUniquePeriodicWork(NOM_TRAVAIL, ExistingPeriodicWorkPolicy.UPDATE, requete)
        }

        /**
         * Un passage tout de suite (dès qu'un réseau est là) : à la connexion et au démarrage de l'app.
         * REPLACE : deux demandes rapprochées ne donnent qu'un passage.
         */
        fun lancerMaintenant(workManager: WorkManager) {
            val requete = OneTimeWorkRequestBuilder<VerificationWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInputData(workDataOf(CLE_IMMEDIAT to true))
                .build()
            workManager.enqueueUniqueWork(NOM_TRAVAIL_IMMEDIAT, ExistingWorkPolicy.REPLACE, requete)
        }
    }
}
