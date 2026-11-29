package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.domain.models.Etablissement

/** Établissement reçu dans une offre ; siteWeb n'est envoyé que par le détail. */
data class EtablissementDto(
    val id: Long,
    val nom: String,
    val ville: String,
    val siteWeb: String?
)

fun EtablissementDto.toEtablissement(): Etablissement {
    return Etablissement(id = id, nom = nom, ville = ville, siteWeb = siteWeb)
}
