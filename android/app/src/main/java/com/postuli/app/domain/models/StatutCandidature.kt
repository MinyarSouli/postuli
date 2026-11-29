package com.postuli.app.domain.models

/**
 * Statuts d'une candidature (section 10 du cahier des charges) :
 * A_ENVOYER → ENVOYEE_CONFIRMEE (faux site, posé par le serveur) ou ENVOYEE_DECLAREE (l'étudiante a envoyé
 * elle-même sur le vrai site) → EN_ETUDE, ACCEPTEE, REFUSEE, LISTE_ATTENTE. Après l'envoi, c'est l'étudiante
 * qui met le statut à jour. ACCEPTEE et REFUSEE sont finaux.
 */
enum class StatutCandidature(val libelle: String) {
    A_ENVOYER("À envoyer"),
    ENVOYEE_CONFIRMEE("Envoyée · confirmée"),
    ENVOYEE_DECLAREE("Envoyée · déclarée"),
    EN_ETUDE("En étude"),
    ACCEPTEE("Acceptée"),
    REFUSEE("Refusée"),
    LISTE_ATTENTE("Liste d'attente");

    /** Statuts que l'étudiante peut choisir depuis celui-ci (mêmes transitions que PATCH /candidatures/{id}/statut). */
    val transitionsEtudiante: List<StatutCandidature>
        get() = when (this) {
            A_ENVOYER -> listOf(ENVOYEE_DECLAREE)
            ENVOYEE_CONFIRMEE, ENVOYEE_DECLAREE -> listOf(EN_ETUDE, ACCEPTEE, REFUSEE, LISTE_ATTENTE)
            EN_ETUDE -> listOf(ACCEPTEE, REFUSEE, LISTE_ATTENTE)
            LISTE_ATTENTE -> listOf(ACCEPTEE, REFUSEE, EN_ETUDE)
            ACCEPTEE, REFUSEE -> emptyList()
        }

    val estFinal: Boolean get() = transitionsEtudiante.isEmpty()

    /** Vrai une fois la candidature partie (confirmée par le serveur ou déclarée). */
    val estEnvoyee: Boolean get() = this != A_ENVOYER

    fun peutPasserA(cible: StatutCandidature): Boolean = cible in transitionsEtudiante

    companion object {
        fun depuis(code: String?): StatutCandidature? = entries.firstOrNull { it.name == code }
    }
}
