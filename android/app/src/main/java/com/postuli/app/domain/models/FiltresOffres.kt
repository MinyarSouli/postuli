package com.postuli.app.domain.models

/** Filtres de la liste des offres (BF9) ; null = filtre non utilisé. Par défaut : offres ouvertes seulement. */
data class FiltresOffres(
    val domaine: String? = null,
    val type: TypeOffre? = null,
    val ville: String? = null,
    val ouvertesUniquement: Boolean = true
)
