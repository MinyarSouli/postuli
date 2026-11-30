package com.postuli.app.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.postuli.app.data.data_sources.local.RappelsStore
import com.postuli.app.data.data_sources.local.TokenStore
import com.postuli.app.data.data_sources.local.dao.CandidatureDao
import com.postuli.app.data.data_sources.local.dao.DossierDao
import com.postuli.app.data.data_sources.local.dao.OffreDao
import com.postuli.app.data.data_sources.local.entities.toCandidature
import com.postuli.app.data.data_sources.local.entities.toDossier
import com.postuli.app.data.data_sources.local.entities.toOffre
import com.postuli.app.data.data_sources.notification.NotificationsLocales
import com.postuli.app.data.repositories.CandidatureRepository
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.correspondAuxPreferences
import com.postuli.app.domain.models.peutPostuler
import com.postuli.app.domain.models.rappelsDus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Vérification périodique (toutes les 15 minutes, le minimum permis par Android), qui fait le travail des
 * notifications SANS FCM (phase 16) :
 * 1. nouvelles offres : relit la liste sur le serveur (même si le cache a moins de 6 h) ; celles qui apparaissent
 *    et correspondent aux préférences (BF22, même règle que le serveur) font l'objet d'une notification ;
 * 2. candidatures : relit les statuts (un envoi confirmé est notifié par SynchronisationCandidatures, BF23) ;
 * 3. rappels J − 3 et J − 1 des candidatures à envoyer (BF23) : calculés sur le téléphone, donc même hors ligne,
 *    chacun montré une seule fois (RappelsStore).
 * Sans réseau, les étapes 1 et 2 sont simplement sautées : le prochain passage les fera.
 */
@HiltWorker
class VerificationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val tokenStore: TokenStore,
    private val offreRepository: OffreRepository,
    private val candidatureRepository: CandidatureRepository,
    private val offreDao: OffreDao,
    private val dossierDao: DossierDao,
    private val candidatureDao: CandidatureDao,
    private val rappelsStore: RappelsStore,
    private val notifications: NotificationsLocales
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (tokenStore.etudiant.first() == null) return Result.success()
        signalerNouvellesOffres()
        horsLigneToleree { candidatureRepository.rafraichirCandidatures(forcer = true) }
        signalerDatesLimites()
        return Result.success()
    }

    private suspend fun signalerNouvellesOffres() {
        val avant = offreDao.trouverOffres().map { it.id }.toSet()
        if (!horsLigneToleree { offreRepository.verifierNouvellesOffres() }) return
        // Premier téléchargement : tout serait « nouveau », on ne notifie pas toute la liste
        if (avant.isEmpty()) return
        val dossier = dossierDao.trouverDossier()?.toDossier() ?: return
        val nouvelles = offreDao.trouverOffres()
            .filter { it.id !in avant }
            .map { it.toOffre() }
            .filter { it.peutPostuler() && correspondAuxPreferences(it, dossier) }
        notifications.nouvellesOffres(nouvelles)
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

        /**
         * Planifie la vérification toutes les 15 minutes ; UPDATE : une vérification déjà planifiée prend la nouvelle
         * période (un téléphone qui avait l'ancienne, 6 h, passe à 15 minutes sans réinstaller l'app).
         */
        fun planifier(workManager: WorkManager) {
            val requete = PeriodicWorkRequestBuilder<VerificationWorker>(15, TimeUnit.MINUTES).build()
            workManager.enqueueUniquePeriodicWork(NOM_TRAVAIL, ExistingPeriodicWorkPolicy.UPDATE, requete)
        }
    }
}
