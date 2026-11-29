package com.postuli.app.domain.models

/** Établissement qui publie une offre ; siteWeb n'est connu que dans le détail. */
data class Etablissement(
    val id: Long,
    val nom: String,
    val ville: String,
    val siteWeb: String? = null
)
