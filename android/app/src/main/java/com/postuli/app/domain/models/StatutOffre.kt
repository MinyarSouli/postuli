package com.postuli.app.domain.models

/** Statut d'une offre côté serveur (l'étudiante ne reçoit jamais A_VALIDER). */
enum class StatutOffre(val libelle: String) {
    A_VALIDER("À valider"),
    OUVERTE("Ouverte"),
    FERMEE("Fermée");

    companion object {
        /** Le statut correspondant au code reçu de l'API, ou null s'il est absent ou inconnu. */
        fun depuis(code: String?): StatutOffre? = entries.firstOrNull { it.name == code }
    }
}
