package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.domain.models.SyncStatus

/** Une candidature reçue du serveur (GET /candidatures, POST, PATCH). dateEnvoi et updatedAt : instants ISO. */
data class CandidatureDto(
    val id: Long,
    val offre: OffreCandidatureDto,
    val statut: String,
    val scoreCalcule: Double?,
    val dateEnvoi: String?,
    val updatedAt: String?,
    /** Numéro de dossier du faux site (correctif 06). */
    val numeroDossier: String? = null,
    /** Instant ISO de la décision de l'établissement (correctif 06). */
    val dateDecision: String? = null
)

/** Résumé de l'offre dans une candidature. */
data class OffreCandidatureDto(
    val id: Long,
    val titre: String,
    val etablissement: String,
    val dateLimite: String?
)

/**
 * Corps de POST /candidatures, et d'un élément de POST /candidatures/batch.
 * eligibilite : verdict du juge de l'app (ELIGIBLE, PIECES_MANQUANTES, A_COMPLETER, NON_ELIGIBLE) ; le serveur
 * n'envoie automatiquement au faux site que pour ELIGIBLE (correctif 03). Absent dans les envois mis en file
 * d'attente avant le correctif : la candidature reste alors « À envoyer ».
 */
data class CandidatureRequestDto(
    val offreId: Long,
    val scoreCalcule: Double?,
    val eligibilite: String? = null
)

data class BatchRequestDto(val candidatures: List<CandidatureRequestDto>)

data class BatchResultDto(
    val creees: List<CandidatureDto>,
    val echecs: List<EchecDto>
)

/** Offre refusée dans un lot : même code que l'erreur simple (INTROUVABLE, CONFLIT, REGLE_METIER). */
data class EchecDto(
    val offreId: Long,
    val code: String,
    val message: String
)

/** Corps de PATCH /candidatures/{id}/statut. */
data class StatutRequestDto(
    val statut: String,
    /** Avec ENVOYEE_DECLAREE : numéro de dossier donné par le site (correctif 07). */
    val numeroDossier: String? = null
)

/** Ligne de cache identique au serveur (SYNCED) : le serveur gagne pour les statuts (section 4.4). */
fun CandidatureDto.toCandidatureEntity(etudiantId: Long, maintenant: Long): CandidatureEntity {
    return CandidatureEntity(
        offreId = offre.id,
        etudiantId = etudiantId,
        serveurId = id,
        offreTitre = offre.titre,
        etablissement = offre.etablissement,
        dateLimite = offre.dateLimite,
        statut = statut,
        statutDemande = null,
        scoreCalcule = scoreCalcule,
        dateEnvoi = dateEnvoi,
        syncStatus = SyncStatus.SYNCED,
        messageErreur = null,
        lastFetchedAt = maintenant,
        numeroDossier = numeroDossier,
        dateDecision = dateDecision
    )
}
