package com.postuli.app.data.data_sources.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.postuli.app.data.data_sources.remote.dto.ConditionDto
import com.postuli.app.data.data_sources.remote.dto.toCondition
import com.postuli.app.domain.models.Etablissement
import com.postuli.app.domain.models.Offre
import com.postuli.app.domain.models.OffreDetail
import com.postuli.app.domain.models.StatutOffre
import com.postuli.app.domain.models.TypeOffre
import java.time.Instant
import java.time.LocalDate

/**
 * Une ligne de la table « offre » du cache Room (section 6.2).
 * - Les champs de la liste viennent de GET /offres ; ceux du détail (lien, conditions, pièces, formule, seuil)
 *   de GET /offres/{id}, et restent null tant que le détail n'a jamais été téléchargé.
 * - Dates en texte « yyyy-MM-dd » (l'ordre alphabétique est aussi l'ordre chronologique).
 * - Conditions, pièces et formule en texte JSON, comme le prévoit le cahier des charges.
 */
@Entity(tableName = "offre")
data class OffreEntity(
    @PrimaryKey val id: Long,
    val titre: String,
    val type: String?,
    val domaine: String?,
    val etablissementId: Long,
    val etablissementNom: String,
    val etablissementVille: String,
    val etablissementSiteWeb: String?,
    val nbPlaces: Int?,
    val dateOuverture: String?,
    val dateLimite: String?,
    val statut: String?,
    val lienOfficiel: String?,
    val conditionsJson: String?,
    val piecesJson: String?,
    val formuleJson: String?,
    val seuilAnneePrecedente: Double?,
    /** Heure (millisecondes) de la dernière mise à jour de la liste qui contenait cette offre. */
    val lastFetchedAt: Long,
    /** Heure (millisecondes) du dernier téléchargement du détail ; null = détail jamais téléchargé. */
    val detailFetchedAt: Long?
)

/** Convertit les listes et la formule en JSON (et inversement) pour les ranger dans une colonne texte. */
internal val gson = Gson()

fun OffreEntity.toOffre(): Offre {
    return Offre(
        id = id,
        titre = titre,
        type = TypeOffre.depuis(type),
        domaine = domaine,
        etablissement = toEtablissement(),
        nbPlaces = nbPlaces,
        dateOuverture = dateOuverture?.let { LocalDate.parse(it) },
        dateLimite = dateLimite?.let { LocalDate.parse(it) },
        statut = StatutOffre.depuis(statut)
    )
}

/** Détail de l'offre, ou null si le détail n'a encore jamais été téléchargé. */
fun OffreEntity.toOffreDetail(): OffreDetail? {
    val telechargeLe = detailFetchedAt ?: return null
    val conditions: List<ConditionDto> = conditionsJson
        ?.let { gson.fromJson(it, object : TypeToken<List<ConditionDto>>() {}.type) }
        ?: emptyList()
    val pieces: List<String> = piecesJson
        ?.let { gson.fromJson(it, object : TypeToken<List<String>>() {}.type) }
        ?: emptyList()
    val formule: Map<String, Any> = formuleJson
        ?.let { gson.fromJson(it, object : TypeToken<Map<String, Any>>() {}.type) }
        ?: emptyMap()
    return OffreDetail(
        id = id,
        titre = titre,
        type = TypeOffre.depuis(type),
        domaine = domaine,
        etablissement = toEtablissement(),
        nbPlaces = nbPlaces,
        dateOuverture = dateOuverture?.let { LocalDate.parse(it) },
        dateLimite = dateLimite?.let { LocalDate.parse(it) },
        lienOfficiel = lienOfficiel,
        statut = StatutOffre.depuis(statut),
        conditions = conditions.map { it.toCondition() },
        piecesRequises = pieces,
        formuleScore = formule,
        seuilAnneePrecedente = seuilAnneePrecedente,
        misAJourLe = Instant.ofEpochMilli(telechargeLe)
    )
}

private fun OffreEntity.toEtablissement(): Etablissement {
    return Etablissement(
        id = etablissementId,
        nom = etablissementNom,
        ville = etablissementVille,
        siteWeb = etablissementSiteWeb
    )
}
