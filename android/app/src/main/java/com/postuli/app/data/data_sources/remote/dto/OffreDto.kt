package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.data.data_sources.local.entities.OffreEntity

/** Une offre de la liste GET /offres (comme CoinDto dans Crypto). Les dates arrivent en texte « yyyy-MM-dd ». */
data class OffreDto(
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
    val statut: String?
)

/**
 * Ligne de cache pour cette offre de la liste. Les champs du détail (lien, conditions, pièces, formule, seuil)
 * ne sont pas dans la liste : on garde ceux déjà en cache, pour ne pas perdre un détail téléchargé.
 */
fun OffreDto.toOffreEntity(maintenant: Long, enCache: OffreEntity?): OffreEntity {
    return OffreEntity(
        id = id,
        titre = titre,
        type = type,
        domaine = domaine,
        etablissementId = etablissement.id,
        etablissementNom = etablissement.nom,
        etablissementVille = etablissement.ville,
        ville = ville,
        etablissementSiteWeb = etablissement.siteWeb ?: enCache?.etablissementSiteWeb,
        nbPlaces = nbPlaces,
        dateOuverture = dateOuverture,
        dateLimite = dateLimite,
        statut = statut,
        lienOfficiel = enCache?.lienOfficiel,
        conditionsJson = enCache?.conditionsJson,
        piecesJson = enCache?.piecesJson,
        formuleJson = enCache?.formuleJson,
        seuilAnneePrecedente = enCache?.seuilAnneePrecedente,
        lastFetchedAt = maintenant,
        detailFetchedAt = enCache?.detailFetchedAt
    )
}
