package com.postuli.app.data.repositories

import androidx.room.withTransaction
import androidx.work.WorkManager
import com.postuli.app.common.Constants
import com.postuli.app.data.data_sources.local.PostuliLocalDB
import com.postuli.app.data.data_sources.local.TokenStore
import com.postuli.app.data.data_sources.local.dao.CandidatureDao
import com.postuli.app.data.data_sources.local.dao.OffreDao
import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.data.data_sources.local.entities.ChangementStatut
import com.postuli.app.data.data_sources.local.entities.PendingOperationEntity
import com.postuli.app.data.data_sources.local.entities.gson
import com.postuli.app.data.data_sources.remote.dto.CandidatureRequestDto
import com.postuli.app.data.sync.SyncWorker
import com.postuli.app.data.sync.SynchronisationCandidatures
import com.postuli.app.domain.models.DemandeCandidature
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Candidatures offline-first : Room + file d'attente (PendingOperationEntity) + SyncWorker. */
class CandidatureRepositoryImpl @Inject constructor(
    private val db: PostuliLocalDB,
    private val dao: CandidatureDao,
    private val offreDao: OffreDao,
    private val synchronisation: SynchronisationCandidatures,
    private val tokenStore: TokenStore,
    private val workManager: WorkManager
) : CandidatureRepository {

    override fun getCandidatures(): Flow<List<CandidatureEntity>> = dao.getCandidatures()

    override fun getDerniereLecture(): Flow<Long?> = dao.getDerniereLecture()

    override suspend fun trouverCandidature(offreId: Long): CandidatureEntity? = dao.trouverCandidature(offreId)

    override suspend fun rafraichirCandidatures(forcer: Boolean) {
        val etudiantId = tokenStore.etudiant.first()?.id ?: return
        if (dao.nombreOperations() > 0) SyncWorker.planifier(workManager)
        val derniere = dao.derniereLecture()
        val maintenant = System.currentTimeMillis()
        if (!forcer && derniere != null && maintenant - derniere < Constants.DUREE_VALIDITE_CACHE_MS) return
        synchronisation.relire(etudiantId)
    }

    override suspend fun postuler(demandes: List<DemandeCandidature>): Int {
        val etudiantId = tokenStore.etudiant.first()?.id ?: throw IllegalStateException("Aucune session.")
        val maintenant = System.currentTimeMillis()
        var creees = 0
        db.withTransaction {
            demandes.forEachIndexed { rang, demande ->
                val offre = offreDao.trouverOffre(demande.offreId) ?: return@forEachIndexed
                val existante = dao.trouverCandidature(demande.offreId)
                // Une candidature déjà là n'est pas recréée, sauf si sa création avait été refusée (nouvel essai)
                if (existante != null && !(existante.syncStatus == SyncStatus.FAILED && existante.serveurId == null)) {
                    return@forEachIndexed
                }
                dao.upsert(
                    CandidatureEntity(
                        offreId = offre.id,
                        etudiantId = etudiantId,
                        serveurId = null,
                        offreTitre = offre.titre,
                        etablissement = offre.etablissementNom,
                        dateLimite = offre.dateLimite,
                        statut = StatutCandidature.A_ENVOYER.name,
                        statutDemande = null,
                        scoreCalcule = demande.scoreCalcule,
                        dateEnvoi = null,
                        syncStatus = SyncStatus.PENDING,
                        messageErreur = null,
                        lastFetchedAt = maintenant
                    )
                )
                dao.ajouterOperation(
                    PendingOperationEntity(
                        etudiantId = etudiantId,
                        type = PendingOperationEntity.POSTULER,
                        offreId = offre.id,
                        payload = gson.toJson(CandidatureRequestDto(offre.id, demande.scoreCalcule, demande.eligibilite?.name)),
                        // + rang : garde l'ordre des offres d'un même lot
                        createdAt = maintenant + rang
                    )
                )
                creees++
            }
        }
        if (creees > 0) SyncWorker.planifier(workManager)
        return creees
    }

    override suspend fun changerStatut(offreId: Long, statut: StatutCandidature, numeroDossier: String?) {
        val candidature = dao.trouverCandidature(offreId) ?: throw IllegalStateException("Candidature introuvable.")
        db.withTransaction {
            // Un seul changement en attente par candidature : le dernier choix de l'étudiante remplace le précédent
            dao.trouverOperations()
                .filter { it.offreId == offreId && it.type == PendingOperationEntity.CHANGER_STATUT }
                .forEach { dao.supprimerOperation(it.id) }
            dao.ajouterOperation(
                PendingOperationEntity(
                    etudiantId = candidature.etudiantId,
                    type = PendingOperationEntity.CHANGER_STATUT,
                    offreId = offreId,
                    payload = gson.toJson(ChangementStatut(offreId, statut.name, numeroDossier)),
                    createdAt = System.currentTimeMillis()
                )
            )
            dao.upsert(
                candidature.copy(
                    statutDemande = statut.name,
                    syncStatus = SyncStatus.PENDING,
                    messageErreur = null,
                    numeroDossier = numeroDossier ?: candidature.numeroDossier
                )
            )
        }
        SyncWorker.planifier(workManager)
    }

    override suspend fun retirer(offreId: Long) {
        val candidature = dao.trouverCandidature(offreId) ?: return
        if (candidature.serveurId != null) return
        db.withTransaction {
            dao.supprimerOperationsDe(offreId)
            dao.supprimer(offreId)
        }
    }

    override suspend fun preparerSession(etudiantId: Long) {
        dao.supprimerOperationsAutresEtudiantes(etudiantId)
        dao.supprimerAutresEtudiantes(etudiantId)
        if (dao.nombreOperations() > 0) SyncWorker.planifier(workManager)
    }

    override suspend fun effacerDonneesLocales() {
        dao.supprimerToutesOperations()
        dao.supprimerTout()
    }
}
