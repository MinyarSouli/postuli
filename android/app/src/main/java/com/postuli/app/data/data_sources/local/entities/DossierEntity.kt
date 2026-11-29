package com.postuli.app.data.data_sources.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.postuli.app.data.data_sources.remote.dto.DossierRequestDto
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.TypeOffre
import java.time.Instant
import java.time.LocalDate

/**
 * Le dossier de l'étudiante connectée dans le cache Room (section 6.2) : une seule ligne.
 * - Dates en texte « yyyy-MM-dd », listes en JSON (comme OffreEntity).
 * - syncStatus PENDING = modifié sur le téléphone, pas encore envoyé ; SyncWorker l'enverra.
 * - localUpdatedAt change à chaque modification locale : SyncWorker s'en sert pour savoir si l'étudiante
 *   a encore modifié le dossier PENDANT l'envoi (dans ce cas, il ne le marque pas SYNCED).
 */
@Entity(tableName = "dossier")
data class DossierEntity(
    @PrimaryKey val etudiantId: Long,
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
    val domainesJson: String,
    val typesSouhaitesJson: String,
    val villesJson: String,
    val version: Int,
    val syncStatus: SyncStatus,
    val messageErreur: String?,
    /** Heure (millisecondes) de la dernière modification sur le téléphone. */
    val localUpdatedAt: Long,
    /** Heure (millisecondes) de la dernière réception depuis le serveur. */
    val lastFetchedAt: Long
)

fun DossierEntity.toDossier(): Dossier {
    val codesTypes: List<String> = typesSouhaitesJson.depuisJson()
    return Dossier(
        cin = cin,
        dateNaissance = dateNaissance?.let { LocalDate.parse(it) },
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
        domaines = domainesJson.depuisJson(),
        typesSouhaites = codesTypes.mapNotNull { TypeOffre.depuis(it) },
        villes = villesJson.depuisJson(),
        version = version,
        syncStatus = syncStatus,
        messageErreur = messageErreur,
        misAJourLe = Instant.ofEpochMilli(lastFetchedAt)
    )
}

/** Nouvelle version locale du dossier (modifiée par l'étudiante) : PENDING, en attente d'envoi. */
fun Dossier.toDossierEntity(ancienne: DossierEntity, maintenant: Long): DossierEntity {
    return ancienne.copy(
        cin = cin,
        dateNaissance = dateNaissance?.toString(),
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
        domainesJson = gson.toJson(domaines),
        typesSouhaitesJson = gson.toJson(typesSouhaites.map { it.name }),
        villesJson = gson.toJson(villes),
        syncStatus = SyncStatus.PENDING,
        messageErreur = null,
        localUpdatedAt = maintenant
    )
}

/** Corps de PUT /dossier envoyé par SyncWorker. */
fun DossierEntity.toDossierRequestDto(): DossierRequestDto {
    return DossierRequestDto(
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
        domaines = domainesJson.depuisJson(),
        typesSouhaites = typesSouhaitesJson.depuisJson(),
        villes = villesJson.depuisJson()
    )
}
