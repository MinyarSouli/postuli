package com.postuli.app.domain.models

import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Une candidature de l'étudiante (BF16 à BF18), telle que le téléphone la connaît.
 * Une seule candidature par offre (contrainte du serveur) : l'offre l'identifie.
 */
data class Candidature(
    val offreId: Long,
    /** Id donné par le serveur ; null tant que la candidature n'a pas été enregistrée par lui. */
    val serveurId: Long?,
    val offreTitre: String,
    val etablissement: String,
    val dateLimite: LocalDate?,
    /** Dernier statut confirmé par le serveur (A_ENVOYER pour une candidature pas encore envoyée). */
    val statut: StatutCandidature,
    /** Changement de statut demandé hors ligne, pas encore accepté par le serveur. */
    val statutDemande: StatutCandidature?,
    val scoreCalcule: Double?,
    val dateEnvoi: LocalDate?,
    /** PENDING = en file d'attente ; FAILED = refusée par le serveur (voir messageErreur). */
    val syncStatus: SyncStatus,
    val messageErreur: String?,
    /** Numéro de dossier du faux site (envoi automatique, correctif 06). */
    val numeroDossier: String? = null,
    /** Jour de la décision de l'établissement (correctif 06). */
    val dateDecision: LocalDate? = null
) {
    /** Vrai si le serveur n'a pas encore enregistré la candidature elle-même. */
    val enAttenteDeCreation: Boolean get() = serveurId == null && syncStatus == SyncStatus.PENDING
}

/** Ce que l'écran « Mes candidatures » lit dans le cache : les candidatures et leur fraîcheur. */
data class CandidaturesEnCache(
    val candidatures: List<Candidature>,
    /** Dernière lecture réussie sur le serveur ; null si aucune candidature ne vient encore du serveur. */
    val misAJourLe: Instant?
)

/**
 * Candidatures encore « à envoyer » dont la date limite approche (BF19) : de aujourd'hui à J + [jours].
 * Une date dépassée n'est plus signalée (il est trop tard) ; une candidature sans date limite non plus.
 */
fun candidaturesUrgentes(
    candidatures: List<Candidature>,
    aujourdhui: LocalDate = LocalDate.now(),
    jours: Long = JOURS_AVANT_RAPPEL
): List<Candidature> = candidatures.filter { candidature ->
    val limite = candidature.dateLimite ?: return@filter false
    val restant = ChronoUnit.DAYS.between(aujourdhui, limite)
    candidature.statut == StatutCandidature.A_ENVOYER &&
        candidature.statutDemande == null &&
        candidature.syncStatus != SyncStatus.FAILED &&
        restant in 0..jours
}

/** Avertir à J − 3 (et J − 1 pour les notifications de la phase 16). */
const val JOURS_AVANT_RAPPEL = 3L

/** Un rappel de date limite à afficher : palier 3 (« dans 3 jours ») ou 1 (« demain »), et le nombre de jours restants. */
data class RappelDateLimite(val candidature: Candidature, val palier: Int, val joursRestants: Long)

/**
 * Rappels J − 3 et J − 1 (BF23) pour les candidatures encore « à envoyer ». Les paliers couvrent deux jours
 * (3 ou 2 jours restants → palier 3 ; 1 ou 0 → palier 1) : un téléphone éteint le jour J − 3 reçoit quand même
 * son rappel le lendemain. Chaque palier n'est montré qu'une fois (l'appelant retient ceux déjà envoyés).
 */
fun rappelsDus(candidatures: List<Candidature>, aujourdhui: LocalDate = LocalDate.now()): List<RappelDateLimite> =
    candidaturesUrgentes(candidatures, aujourdhui).mapNotNull { candidature ->
        val restant = ChronoUnit.DAYS.between(aujourdhui, candidature.dateLimite ?: return@mapNotNull null)
        val palier = when (restant) {
            2L, 3L -> 3
            0L, 1L -> 1
            else -> return@mapNotNull null
        }
        RappelDateLimite(candidature, palier, restant)
    }

/** Décisions de l'établissement (BF18) qui font l'objet d'une notification (correctif 06). */
val STATUTS_DECISION = setOf(StatutCandidature.ACCEPTEE, StatutCandidature.REFUSEE, StatutCandidature.LISTE_ATTENTE)

/**
 * Candidatures dont le serveur annonce une décision NOUVELLE (correctif 06) : statut serveur ACCEPTEE, REFUSEE ou
 * LISTE_ATTENTE, différent du statut connu sur le téléphone. Pas de notification pour une candidature encore inconnue
 * du téléphone (première lecture après la connexion), ni pour un statut que l'étudiante a demandé elle-même.
 */
fun decisionsANotifier(locales: List<Candidature>, serveur: List<Candidature>): List<Candidature> {
    val parOffre = locales.associateBy { it.offreId }
    return serveur.filter { nouvelle ->
        val locale = parOffre[nouvelle.offreId]
        nouvelle.statut in STATUTS_DECISION && locale != null &&
            locale.statut != nouvelle.statut && locale.statutDemande != nouvelle.statut
    }
}
