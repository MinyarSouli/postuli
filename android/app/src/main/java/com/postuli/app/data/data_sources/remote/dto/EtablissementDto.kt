package com.postuli.app.data.data_sources.remote.dto

/** Établissement reçu dans une offre ; siteWeb n'est envoyé que par le détail. Rangé à plat dans OffreEntity. */
data class EtablissementDto(
    val id: Long,
    val nom: String,
    val ville: String,
    val siteWeb: String?
)
