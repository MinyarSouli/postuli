package com.postuli.app.domain.models

/** Type de formation proposé par une offre, avec son libellé affiché. */
enum class TypeOffre(val libelle: String) {
    MASTERE_PRO("Mastère professionnel"),
    MASTERE_RECHERCHE("Mastère de recherche"),
    INGENIEUR("Cycle ingénieur");

    companion object {
        /** Le type correspondant au code reçu de l'API, ou null s'il est absent ou inconnu. */
        fun depuis(code: String?): TypeOffre? = entries.firstOrNull { it.name == code }
    }
}
