package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.domain.models.Condition

/** Une condition d'admission du détail d'une offre. */
data class ConditionDto(
    val id: Long,
    val type: String,
    val valeur: String,
    val cible: String?
)

fun ConditionDto.toCondition(): Condition {
    return Condition(id = id, type = type, valeur = valeur, cible = cible)
}
