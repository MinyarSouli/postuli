package com.postuli.app.domain.models

import java.time.LocalDate

/**
 * Filtres de la liste des offres (BF9) ; null = filtre non utilisé. Par défaut : offres ouvertes seulement.
 * classerParScore : ordre de la liste (BF15), sinon date limite la plus proche d'abord.
 */
data class FiltresOffres(
    val domaine: String? = null,
    val type: TypeOffre? = null,
    val ville: String? = null,
    val ouvertesUniquement: Boolean = true,
    val classerParScore: Boolean = false
) {
    /**
     * Vrai si l'offre passe tous les filtres. Mêmes règles que le serveur (GET /offres) :
     * domaine et ville sans tenir compte des majuscules ; « ouverte » = statut OUVERTE et date limite
     * non dépassée (une offre sans date limite compte comme ouverte).
     */
    fun accepte(offre: Offre, aujourdhui: LocalDate = LocalDate.now()): Boolean {
        // Correctif 06 : noms comparés sans majuscules ni accents ; ville de l'offre
        if (domaine != null && !memeLibelle(domaine, offre.domaine)) return false
        if (type != null && type != offre.type) return false
        if (ville != null && !memeLibelle(ville, offre.ville)) return false
        if (ouvertesUniquement) {
            if (offre.statut != StatutOffre.OUVERTE) return false
            if (offre.dateLimite != null && offre.dateLimite.isBefore(aujourdhui)) return false
        }
        return true
    }
}
