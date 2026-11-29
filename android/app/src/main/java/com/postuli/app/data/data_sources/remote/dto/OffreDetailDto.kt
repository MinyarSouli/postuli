package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.domain.models.OffreDetail
import com.postuli.app.domain.models.StatutOffre
import com.postuli.app.domain.models.TypeOffre
import java.time.LocalDate

/** Détail d'une offre GET /offres/{id} (comme CoinDetailDto dans Crypto). */
data class OffreDetailDto(
    val id: Long,
    val titre: String,
    val type: String?,
    val domaine: String?,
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

fun OffreDetailDto.toOffreDetail(): OffreDetail {
    return OffreDetail(
        id = id,
        titre = titre,
        type = TypeOffre.depuis(type),
        domaine = domaine,
        etablissement = etablissement.toEtablissement(),
        nbPlaces = nbPlaces,
        dateOuverture = dateOuverture?.let { LocalDate.parse(it) },
        dateLimite = dateLimite?.let { LocalDate.parse(it) },
        lienOfficiel = lienOfficiel,
        statut = StatutOffre.depuis(statut),
        conditions = conditions.orEmpty().map { it.toCondition() },
        piecesRequises = piecesRequises.orEmpty(),
        formuleScore = formuleScore.orEmpty(),
        seuilAnneePrecedente = seuilAnneePrecedente
    )
}
