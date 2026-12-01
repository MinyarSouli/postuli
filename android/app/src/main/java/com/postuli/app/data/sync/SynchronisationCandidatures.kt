package com.postuli.app.data.sync

import androidx.room.withTransaction
import com.postuli.app.data.data_sources.local.PostuliLocalDB
import com.postuli.app.data.data_sources.local.RappelsStore
import com.postuli.app.data.data_sources.local.dao.CandidatureDao
import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.data.data_sources.local.entities.ChangementStatut
import com.postuli.app.data.data_sources.local.entities.PendingOperationEntity
import com.postuli.app.data.data_sources.local.entities.depuisJson
import com.postuli.app.data.data_sources.local.entities.toCandidature
import com.postuli.app.data.data_sources.notification.NotificationsLocales
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.data_sources.remote.dto.BatchRequestDto
import com.postuli.app.data.data_sources.remote.dto.BatchResultDto
import com.postuli.app.data.data_sources.remote.dto.CandidatureDto
import com.postuli.app.data.data_sources.remote.dto.CandidatureRequestDto
import com.postuli.app.data.data_sources.remote.dto.EchecDto
import com.postuli.app.data.data_sources.remote.dto.StatutRequestDto
import com.postuli.app.data.data_sources.remote.dto.messageApi
import com.postuli.app.data.data_sources.remote.dto.toCandidatureEntity
import com.postuli.app.domain.models.Candidature
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.decisionsANotifier
import retrofit2.HttpException
import java.net.HttpURLConnection
import javax.inject.Inject

/**
 * Envoi de la file d'attente des candidatures (PendingOperationEntity) et application de la liste du serveur.
 * Utilisé par SyncWorker (envoi) et par CandidatureRepositoryImpl (relecture). Une candidature qui passe à
 * ENVOYEE_CONFIRMEE (envoi confirmé par le faux site) est notifiée sur le téléphone (BF23).
 * Ordre : toutes les candidatures à créer d'abord (une seule requête groupée s'il y en a plusieurs),
 * puis les changements de statut (ils ont besoin de l'id donné par le serveur).
 * Les exceptions réseau (IOException) et serveur (5xx, 401) remontent à SyncWorker, qui réessaiera.
 */
class SynchronisationCandidatures @Inject constructor(
    private val api: PostuliApi,
    private val db: PostuliLocalDB,
    private val dao: CandidatureDao,
    private val notifications: NotificationsLocales,
    private val notificationsDejaAffichees: RappelsStore
) {

    /** Envoie les opérations en attente ; renvoie l'étudiante concernée, ou null s'il n'y avait rien à envoyer. */
    suspend fun envoyerOperationsEnAttente(): Long? {
        val operations = dao.trouverOperations()
        if (operations.isEmpty()) return null
        operations.filter { it.type == PendingOperationEntity.POSTULER }
            .chunked(TAILLE_MAX_LOT)
            .forEach { envoyerPostulations(it) }
        dao.trouverOperations()
            .filter { it.type == PendingOperationEntity.CHANGER_STATUT }
            .forEach { envoyerChangement(it) }
        return operations.first().etudiantId
    }

    /** Relit la liste du serveur et l'applique au cache (le serveur gagne pour les statuts, section 4.4). */
    suspend fun relire(etudiantId: Long) {
        appliquerListeServeur(etudiantId, api.getCandidatures(), System.currentTimeMillis())
    }

    private suspend fun envoyerPostulations(operations: List<PendingOperationEntity>) {
        val demandes = operations.map { it.payload.depuisJson<CandidatureRequestDto>() }
        operations.forEach { dao.compterEssai(it.id) }
        val resultat = if (demandes.size == 1) {
            // Une seule offre : POST /candidatures ; ses erreurs sont converties au format du lot
            try {
                BatchResultDto(creees = listOf(api.postuler(demandes.first())), echecs = emptyList())
            } catch (e: HttpException) {
                if (!estRefusDefinitif(e)) throw e
                BatchResultDto(emptyList(), listOf(EchecDto(demandes.first().offreId, codeErreur(e), e.messageApi("Candidature refusée."))))
            }
        } else {
            try {
                api.postulerGroupe(BatchRequestDto(demandes))
            } catch (e: HttpException) {
                // Lot refusé en entier (ex. 422 : aucun dossier enregistré sur le serveur)
                if (!estRefusDefinitif(e)) throw e
                val message = e.messageApi("Candidatures refusées.")
                BatchResultDto(emptyList(), demandes.map { EchecDto(it.offreId, codeErreur(e), message) })
            }
        }

        val maintenant = System.currentTimeMillis()
        db.withTransaction {
            resultat.creees.forEach { creee -> enregistrerCreation(creee, maintenant) }
            resultat.echecs.forEach { echec -> enregistrerEchec(echec) }
            operations.forEach { dao.supprimerOperation(it.id) }
        }
        // Envoyée au faux site dès sa création (correctif 03) : prévenue tout de suite, après l'écriture dans Room
        resultat.creees.filter { it.statut == StatutCandidature.ENVOYEE_CONFIRMEE.name }.forEach { creee ->
            dao.trouverCandidature(creee.offre.id)?.let { notifications.envoiConfirme(it.toCandidature()) }
        }
    }

    private suspend fun enregistrerCreation(creee: CandidatureDto, maintenant: Long) {
        val locale = dao.trouverCandidature(creee.offre.id) ?: return
        val serveur = creee.toCandidatureEntity(locale.etudiantId, maintenant)
        if (creee.statut == StatutCandidature.ENVOYEE_CONFIRMEE.name) {
            // Déjà envoyée par le serveur : un « J'ai envoyé » demandé hors ligne n'a plus lieu d'être
            dao.supprimerOperationsDe(creee.offre.id)
            dao.upsert(serveur)
            return
        }
        // Un changement de statut demandé entre-temps reste en attente (il partira juste après)
        dao.upsert(
            if (locale.statutDemande != null) {
                serveur.copy(statutDemande = locale.statutDemande, syncStatus = SyncStatus.PENDING)
            } else {
                serveur
            }
        )
    }

    private suspend fun enregistrerEchec(echec: EchecDto) {
        val locale = dao.trouverCandidature(echec.offreId) ?: return
        if (echec.code == "CONFLIT") {
            // Le serveur a déjà cette candidature (faite depuis un autre téléphone) : la relecture la remplacera
            dao.upsert(locale.copy(syncStatus = SyncStatus.SYNCED, statutDemande = null))
        } else {
            dao.upsert(locale.copy(syncStatus = SyncStatus.FAILED, messageErreur = echec.message, statutDemande = null))
        }
        dao.supprimerOperationsDe(echec.offreId)
    }

    private suspend fun envoyerChangement(operation: PendingOperationEntity) {
        val changement = operation.payload.depuisJson<ChangementStatut>()
        val locale = dao.trouverCandidature(changement.offreId)
        val serveurId = locale?.serveurId
        if (locale == null || locale.syncStatus == SyncStatus.FAILED) {
            // Candidature retirée ou refusée : le changement n'a plus de sens
            dao.supprimerOperation(operation.id)
            return
        }
        // Création pas encore acceptée par le serveur : le changement attendra le prochain passage
        if (serveurId == null) return
        dao.compterEssai(operation.id)
        try {
            val reponse = api.changerStatut(serveurId, StatutRequestDto(changement.statut, changement.numeroDossier))
            db.withTransaction {
                dao.upsert(reponse.toCandidatureEntity(locale.etudiantId, System.currentTimeMillis()))
                dao.supprimerOperation(operation.id)
            }
        } catch (e: HttpException) {
            if (!estRefusDefinitif(e)) throw e
            db.withTransaction {
                dao.upsert(
                    locale.copy(
                        statutDemande = null,
                        syncStatus = SyncStatus.FAILED,
                        messageErreur = e.messageApi("Changement de statut refusé.")
                    )
                )
                dao.supprimerOperation(operation.id)
            }
        }
    }

    /**
     * Remplace le cache par la liste du serveur, sauf les candidatures qui attendent un envoi (PENDING)
     * et celles refusées à la création (FAILED sans id serveur), que l'étudiante peut encore voir et retirer.
     */
    suspend fun appliquerListeServeur(etudiantId: Long, liste: List<CandidatureDto>, maintenant: Long) {
        var decisions = emptyList<Candidature>()
        val confirmees = db.withTransaction {
            val locales = dao.trouverCandidatures().associateBy { it.offreId }
            // Décision de l'établissement depuis la dernière lecture (correctif 06) : notifiée après l'écriture
            decisions = decisionsANotifier(
                locales.values.map { it.toCandidature() },
                liste.map { it.toCandidatureEntity(etudiantId, maintenant).toCandidature() }
            )
            // Envoi confirmé par le site depuis la dernière lecture (BF23) : à notifier une fois la base à jour
            val nouvellementConfirmees = liste.filter { dto ->
                val locale = locales[dto.offre.id]
                dto.statut == StatutCandidature.ENVOYEE_CONFIRMEE.name &&
                    locale != null && locale.statut != StatutCandidature.ENVOYEE_CONFIRMEE.name
            }
            liste.forEach { dto ->
                val locale = locales[dto.offre.id]
                if (locale == null || locale.syncStatus != SyncStatus.PENDING) {
                    dao.upsert(dto.toCandidatureEntity(etudiantId, maintenant))
                }
            }
            val surLeServeur = liste.map { it.offre.id }.toSet()
            locales.values
                .filter { it.offreId !in surLeServeur && !garderSiAbsenteDuServeur(it) }
                .forEach { dao.supprimer(it.offreId) }
            nouvellementConfirmees
        }
        confirmees.forEach { notifications.envoiConfirme(it.toCandidatureEntity(etudiantId, maintenant).toCandidature()) }
        // Une seule fois par candidature et par décision, même si deux lectures se croisent
        decisions.forEach { candidature ->
            if (notificationsDejaAffichees.premiereFois("decision:${candidature.offreId}:${candidature.statut.name}")) {
                notifications.decision(candidature)
            }
        }
    }

    private fun garderSiAbsenteDuServeur(locale: CandidatureEntity): Boolean =
        locale.syncStatus == SyncStatus.PENDING || (locale.syncStatus == SyncStatus.FAILED && locale.serveurId == null)

    /** 4xx sauf 401 : la demande elle-même est refusée, la renvoyer donnerait le même refus. */
    private fun estRefusDefinitif(e: HttpException): Boolean =
        e.code() in 400..499 && e.code() != HttpURLConnection.HTTP_UNAUTHORIZED

    private fun codeErreur(e: HttpException): String = when (e.code()) {
        HttpURLConnection.HTTP_CONFLICT -> "CONFLIT"
        HttpURLConnection.HTTP_NOT_FOUND -> "INTROUVABLE"
        else -> "REGLE_METIER"
    }

    private companion object {
        /** Le serveur accepte de 1 à 50 offres par lot. */
        const val TAILLE_MAX_LOT = 50
    }
}
