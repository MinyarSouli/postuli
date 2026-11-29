package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.domain.models.CorrespondanceChamp
import com.postuli.app.domain.models.FormulaireAutofill

/** Réponse de GET /autofill/offres/{offreId} : le formulaire à ouvrir et la correspondance de ses champs. */
data class MappingDto(
    val siteId: Long,
    val url: String,
    val envoiAutomatique: Boolean,
    val champs: List<ChampMappingDto>?
)

data class ChampMappingDto(val champSite: String, val champDossier: String)

fun MappingDto.toFormulaire(): FormulaireAutofill {
    return FormulaireAutofill(
        siteId = siteId,
        url = url,
        envoiAutomatique = envoiAutomatique,
        champs = champs.orEmpty().map { CorrespondanceChamp(it.champSite, it.champDossier) }
    )
}
