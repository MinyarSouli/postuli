package com.postuli.app.data.repositories

import androidx.room.withTransaction
import androidx.work.WorkManager
import com.postuli.app.common.Constants
import com.postuli.app.data.data_sources.local.PostuliLocalDB
import com.postuli.app.data.data_sources.local.StockageDocuments
import com.postuli.app.data.data_sources.local.TokenStore
import com.postuli.app.data.data_sources.local.dao.DocumentDao
import com.postuli.app.data.data_sources.local.dao.DossierDao
import com.postuli.app.data.data_sources.local.entities.DocumentEntity
import com.postuli.app.data.data_sources.local.entities.DossierEntity
import com.postuli.app.data.data_sources.local.entities.toDossierEntity
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.data_sources.remote.dto.DocumentDto
import com.postuli.app.data.data_sources.remote.dto.toDocumentEntity
import com.postuli.app.data.data_sources.remote.dto.toDossierEntity
import com.postuli.app.data.sync.SyncWorker
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.FichierChoisi
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.TypeDocument
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Dossier offline-first : Room pour lire et écrire, l'API pour relire, SyncWorker pour envoyer. */
class DossierRepositoryImpl @Inject constructor(
    private val api: PostuliApi,
    private val db: PostuliLocalDB,
    private val dossierDao: DossierDao,
    private val documentDao: DocumentDao,
    private val stockage: StockageDocuments,
    private val tokenStore: TokenStore,
    private val workManager: WorkManager
) : DossierRepository {

    override fun getDossier(): Flow<DossierEntity?> = dossierDao.getDossier()

    override fun getDocuments(): Flow<List<DocumentEntity>> = documentDao.getDocuments()

    override suspend fun rafraichirDossier(forcer: Boolean) {
        val etudiantId = tokenStore.etudiant.first()?.id ?: return
        if (aDesEnvoisEnAttente()) SyncWorker.planifier(workManager)

        val maintenant = System.currentTimeMillis()
        val local = dossierDao.trouverDossier()
        if (!forcer && local != null && maintenant - local.lastFetchedAt < Constants.DUREE_VALIDITE_CACHE_MS) return

        val distant = api.getDossier()
        val fichiersAEffacer = db.withTransaction {
            val actuel = dossierDao.trouverDossier()
            if (actuel == null || actuel.syncStatus == SyncStatus.SYNCED) {
                dossierDao.upsert(distant.toDossierEntity(etudiantId, maintenant))
            } else {
                // Modifié sur le téléphone et pas encore envoyé (ou refusé) : la version de l'étudiante gagne
                dossierDao.marquerLu(maintenant)
            }
            fusionnerDocuments(etudiantId, distant.documents.orEmpty())
        }
        fichiersAEffacer.forEach { stockage.effacer(it) }
    }

    /**
     * Applique la liste des pièces du serveur sans toucher à celles qui attendent un envoi ou ont été refusées
     * (PENDING, FAILED). Renvoie les copies locales devenues inutiles.
     */
    private suspend fun fusionnerDocuments(etudiantId: Long, distants: List<DocumentDto>): List<String> {
        val locaux = documentDao.trouverDocuments().associateBy { it.type }
        val aEffacer = mutableListOf<String>()
        for (distant in distants) {
            val local = locaux[distant.type]
            if (local != null && local.syncStatus != SyncStatus.SYNCED) continue
            // Même pièce qu'en cache : on garde sa copie locale ; pièce différente : l'ancienne copie ne sert plus
            val memePiece = local?.serveurId == distant.id
            if (!memePiece) local?.cheminLocal?.let { aEffacer += it }
            documentDao.upsert(
                distant.toDocumentEntity(etudiantId, if (memePiece) local?.cheminLocal else null, local?.localUpdatedAt ?: 0L)
            )
        }
        val typesDistants = distants.map { it.type }.toSet()
        locaux.values
            .filter { it.syncStatus == SyncStatus.SYNCED && it.type !in typesDistants }
            .forEach { disparu ->
                // Supprimée sur le serveur (depuis un autre téléphone, par exemple) : le serveur gagne
                documentDao.supprimer(disparu.type)
                disparu.cheminLocal?.let { aEffacer += it }
            }
        return aEffacer
    }

    override suspend fun enregistrerDossier(dossier: Dossier) {
        val ancien = dossierDao.trouverDossier()
            ?: throw IllegalStateException("Le dossier n'a pas encore été téléchargé.")
        dossierDao.upsert(dossier.toDossierEntity(ancien, System.currentTimeMillis()))
        SyncWorker.planifier(workManager)
    }

    override suspend fun lireFichier(uri: String): FichierChoisi = stockage.lireFichier(uri)

    override suspend fun ajouterDocument(type: TypeDocument, uri: String, fichier: FichierChoisi) {
        val etudiantId = dossierDao.trouverDossier()?.etudiantId
            ?: throw IllegalStateException("Le dossier n'a pas encore été téléchargé.")
        val format = fichier.format ?: throw IllegalArgumentException("Format non reconnu.")
        val copie = stockage.copier(uri, type, format)
        val ancien = documentDao.trouverDocument(type.name)
        val maintenant = System.currentTimeMillis()
        documentDao.upsert(
            DocumentEntity(
                type = type.name,
                etudiantId = etudiantId,
                // Le serveur remplacera son document de ce type ; on garde son id en attendant
                serveurId = ancien?.serveurId,
                nomFichier = fichier.nom,
                taille = copie.length(),
                cheminLocal = copie.path,
                ajouteLe = maintenant,
                syncStatus = SyncStatus.PENDING,
                messageErreur = null,
                suppressionDemandee = false,
                localUpdatedAt = maintenant
            )
        )
        stockage.effacer(ancien?.cheminLocal)
        SyncWorker.planifier(workManager)
    }

    override suspend fun supprimerDocument(type: TypeDocument) {
        val document = documentDao.trouverDocument(type.name) ?: return
        if (document.serveurId == null) {
            // Jamais envoyée : il suffit de l'oublier
            documentDao.supprimer(type.name)
        } else {
            documentDao.upsert(
                document.copy(
                    cheminLocal = null,
                    syncStatus = SyncStatus.PENDING,
                    messageErreur = null,
                    suppressionDemandee = true,
                    localUpdatedAt = System.currentTimeMillis()
                )
            )
            SyncWorker.planifier(workManager)
        }
        stockage.effacer(document.cheminLocal)
    }

    override suspend fun preparerSession(etudiantId: Long) {
        documentDao.trouverAutresEtudiantes(etudiantId).forEach { stockage.effacer(it.cheminLocal) }
        documentDao.supprimerAutresEtudiantes(etudiantId)
        dossierDao.supprimerAutresEtudiantes(etudiantId)
        if (aDesEnvoisEnAttente()) SyncWorker.planifier(workManager)
    }

    override suspend fun effacerDonneesLocales() {
        SyncWorker.annuler(workManager)
        dossierDao.supprimerTout()
        documentDao.supprimerTout()
        stockage.effacerTout()
    }

    private suspend fun aDesEnvoisEnAttente(): Boolean =
        dossierDao.trouverDossier()?.syncStatus == SyncStatus.PENDING ||
            documentDao.trouverAEnvoyer().isNotEmpty() ||
            documentDao.trouverASupprimer().isNotEmpty()
}
