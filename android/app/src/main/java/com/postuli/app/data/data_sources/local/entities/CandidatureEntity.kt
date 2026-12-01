package com.postuli.app.data.data_sources.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.postuli.app.domain.models.Candidature
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.SyncStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Une candidature dans le cache Room (section 6.2). Clé = l'offre : le serveur n'accepte qu'une candidature
 * par étudiante et par offre.
 * - serveurId null : candidature créée hors ligne, pas encore enregistrée par le serveur (syncStatus PENDING).
 * - statut : dernier statut CONFIRMÉ par le serveur. Une candidature n'est jamais affichée « Envoyée »
 *   avant la réponse du serveur : un changement demandé hors ligne est rangé à part, dans statutDemande.
 */
@Entity(tableName = "candidature")
data class CandidatureEntity(
    @PrimaryKey val offreId: Long,
    val etudiantId: Long,
    val serveurId: Long?,
    val offreTitre: String,
    val etablissement: String,
    /** « yyyy-MM-dd » */
    val dateLimite: String?,
    val statut: String,
    val statutDemande: String?,
    val scoreCalcule: Double?,
    /** Instant ISO donné par le serveur. */
    val dateEnvoi: String?,
    val syncStatus: SyncStatus,
    val messageErreur: String?,
    /** Heure (millisecondes) de la dernière lecture sur le serveur. */
    val lastFetchedAt: Long,
    /** Numéro de dossier donné par le faux site à l'envoi automatique (correctif 06). */
    val numeroDossier: String? = null,
    /** Instant ISO de la décision de l'établissement (acceptée, refusée, liste d'attente), correctif 06. */
    val dateDecision: String? = null
)

fun CandidatureEntity.toCandidature(): Candidature {
    return Candidature(
        offreId = offreId,
        serveurId = serveurId,
        offreTitre = offreTitre,
        etablissement = etablissement,
        dateLimite = dateLimite?.let { LocalDate.parse(it) },
        statut = StatutCandidature.depuis(statut) ?: StatutCandidature.A_ENVOYER,
        statutDemande = StatutCandidature.depuis(statutDemande),
        scoreCalcule = scoreCalcule,
        dateEnvoi = dateEnvoi?.let { texte ->
            runCatching { Instant.parse(texte).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
        },
        syncStatus = syncStatus,
        messageErreur = messageErreur,
        numeroDossier = numeroDossier,
        dateDecision = dateDecision?.let { texte ->
            runCatching { Instant.parse(texte).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
        }
    )
}
