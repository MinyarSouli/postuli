package com.postuli.app.data.data_sources.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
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
    val detailFetchedAt: Long?,
    /** Ville de l'offre (correctif 06, base version 4) ; null = ville de l'établissement. */
    val ville: String? = null
)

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
        statut = StatutOffre.depuis(statut),
        ville = ville ?: etablissementVille
    )
}

/** Détail de l'offre, ou null si le détail n'a encore jamais été téléchargé. */
fun OffreEntity.toOffreDetail(): OffreDetail? {
    val telechargeLe = detailFetchedAt ?: return null
    val conditions: List<ConditionDto> = conditionsJson?.depuisJson() ?: emptyList()
    val pieces: List<String> = piecesJson?.depuisJson() ?: emptyList()
    val formule: Map<String, Any> = formuleJson?.depuisJson() ?: emptyMap()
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
        misAJourLe = Instant.ofEpochMilli(telechargeLe),
        ville = ville ?: etablissementVille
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
