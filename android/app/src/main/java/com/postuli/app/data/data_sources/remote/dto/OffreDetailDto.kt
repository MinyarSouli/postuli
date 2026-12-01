package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.data.data_sources.local.entities.OffreEntity
import com.postuli.app.data.data_sources.local.entities.gson

/** Détail d'une offre GET /offres/{id} (comme CoinDetailDto dans Crypto). */
data class OffreDetailDto(
    val id: Long,
    val titre: String,
    val type: String?,
    val domaine: String?,
    /** Ville de l'offre, ou celle de l'établissement (correctif 06). */
    val ville: String?,
    val etablissement: EtablissementDto,
    val nbPlaces: Int?,
    val dateOuverture: String?,
    val dateLimite: String?,
    val lienOfficiel: String?,
    val statut: String?,
    val conditions: List<ConditionDto>?,
    val piecesRequises: List<String>?,
    val formuleScore: Map<String, Any>?,
    val seuilAnneePrecedente: Double?
)

/**
 * Ligne de cache complète pour cette offre. lastFetchedAt (heure de la liste) est gardé s'il existe :
 * ouvrir un détail ne doit pas faire croire que toute la liste vient d'être mise à jour.
 */
fun OffreDetailDto.toOffreEntity(maintenant: Long, enCache: OffreEntity?): OffreEntity {
    return OffreEntity(
        id = id,
        titre = titre,
        type = type,
        domaine = domaine,
        etablissementId = etablissement.id,
        etablissementNom = etablissement.nom,
        etablissementVille = etablissement.ville,
        ville = ville,
        etablissementSiteWeb = etablissement.siteWeb,
        nbPlaces = nbPlaces,
        dateOuverture = dateOuverture,
        dateLimite = dateLimite,
        statut = statut,
        lienOfficiel = lienOfficiel,
        conditionsJson = gson.toJson(conditions.orEmpty()),
        piecesJson = gson.toJson(piecesRequises.orEmpty()),
        formuleJson = gson.toJson(formuleScore.orEmpty()),
        seuilAnneePrecedente = seuilAnneePrecedente,
        lastFetchedAt = enCache?.lastFetchedAt ?: maintenant,
        detailFetchedAt = maintenant
    )
}
