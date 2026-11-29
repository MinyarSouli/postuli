package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.data.data_sources.local.entities.DossierEntity
import com.postuli.app.data.data_sources.local.entities.gson
import com.postuli.app.domain.models.SyncStatus

/**
 * Dossier reçu de GET et PUT /dossier. Les dates arrivent en texte (« yyyy-MM-dd »).
 * La complétude envoyée par le serveur n'est pas lue : le téléphone la calcule lui-même (mêmes règles).
 */
data class DossierDto(
    val id: Long?,
    val cin: String?,
    val dateNaissance: String?,
    val lieuNaissance: String?,
    val telephone: String?,
    val adresse: String?,
    val bacSection: String?,
    val bacAnnee: Int?,
    val bacMoyenne: Double?,
    val licence: String?,
    val parcours: String?,
    val etablissementOrigine: String?,
    val moyL1: Double?,
    val moyL2: Double?,
    val moyL3: Double?,
    val mention: String?,
    val session: String?,
    val nbRedoublements: Int?,
    val anneeObtention: Int?,
    val domaines: List<String>?,
    val typesSouhaites: List<String>?,
    val villes: List<String>?,
    val documents: List<DocumentDto>?,
    val version: Int,
    val updatedAt: String?
)

/** Ligne de cache du dossier, identique au serveur (SYNCED). */
fun DossierDto.toDossierEntity(etudiantId: Long, maintenant: Long): DossierEntity {
    return DossierEntity(
        etudiantId = etudiantId,
        cin = cin,
        dateNaissance = dateNaissance,
        lieuNaissance = lieuNaissance,
        telephone = telephone,
        adresse = adresse,
        bacSection = bacSection,
        bacAnnee = bacAnnee,
        bacMoyenne = bacMoyenne,
        licence = licence,
        parcours = parcours,
        etablissementOrigine = etablissementOrigine,
        moyL1 = moyL1,
        moyL2 = moyL2,
        moyL3 = moyL3,
        mention = mention,
        session = session,
        nbRedoublements = nbRedoublements,
        anneeObtention = anneeObtention,
        domainesJson = gson.toJson(domaines.orEmpty()),
        typesSouhaitesJson = gson.toJson(typesSouhaites.orEmpty()),
        villesJson = gson.toJson(villes.orEmpty()),
        version = version,
        syncStatus = SyncStatus.SYNCED,
        messageErreur = null,
        localUpdatedAt = maintenant,
        lastFetchedAt = maintenant
    )
}
