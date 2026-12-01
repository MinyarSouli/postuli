package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.domain.models.DemandeCandidature
import com.postuli.app.domain.models.StatutCandidature
import kotlinx.coroutines.flow.Flow

/**
 * Candidatures offline-first (section 4.4), même paire interface / implémentation que les autres repositories.
 * Lecture : Room. Écriture : Room + une opération dans la file d'attente, envoyée par SyncWorker.
 * Pour les statuts, le serveur gagne (c'est lui qui confirme un envoi).
 */
interface CandidatureRepository {
    fun getCandidatures(): Flow<List<CandidatureEntity>>

    /** Heure (millisecondes) de la dernière lecture réussie sur le serveur. */
    fun getDerniereLecture(): Flow<Long?>

    suspend fun trouverCandidature(offreId: Long): CandidatureEntity?

    /** Relit la liste sur le serveur (cache de plus de 6 h, ou [forcer]) ; relance aussi la file d'attente. */
    suspend fun rafraichirCandidatures(forcer: Boolean)

    /**
     * Crée les candidatures sur le téléphone (statut À envoyer, PENDING) et les met en file d'attente.
     * Les offres doivent être dans le cache ; renvoie le nombre de candidatures créées.
     */
    suspend fun postuler(demandes: List<DemandeCandidature>): Int

    /** Demande un changement de statut ; il ne s'affiche comme acquis qu'après la réponse du serveur. */
    suspend fun changerStatut(offreId: Long, statut: StatutCandidature, numeroDossier: String? = null)

    /** Retire une candidature refusée à sa création (elle n'existe pas sur le serveur). */
    suspend fun retirer(offreId: Long)

    /** À la connexion : efface les candidatures d'une autre étudiante, relance la file d'attente. */
    suspend fun preparerSession(etudiantId: Long)

    /** À la déconnexion : efface candidatures et file d'attente. */
    suspend fun effacerDonneesLocales()
}
