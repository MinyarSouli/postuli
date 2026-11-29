package com.postuli.app.domain.models

/**
 * Les 18 champs obligatoires du dossier (mêmes que la complétude du serveur), avec leur libellé
 * leur nom JSON (celui de l'API, ex. « dateNaissance ») et la façon de lire leur valeur.
 * Sert à la complétude, à la validation et au remplissage des formulaires (phase 17).
 */
enum class ChampDossier(val libelle: String, val nomJson: String, val lire: (Dossier) -> Any?) {
    CIN("CIN", "cin", { it.cin }),
    DATE_NAISSANCE("Date de naissance", "dateNaissance", { it.dateNaissance }),
    LIEU_NAISSANCE("Lieu de naissance", "lieuNaissance", { it.lieuNaissance }),
    TELEPHONE("Téléphone", "telephone", { it.telephone }),
    ADRESSE("Adresse", "adresse", { it.adresse }),
    BAC_SECTION("Section du bac", "bacSection", { it.bacSection }),
    BAC_ANNEE("Année du bac", "bacAnnee", { it.bacAnnee }),
    BAC_MOYENNE("Moyenne du bac", "bacMoyenne", { it.bacMoyenne }),
    LICENCE("Licence", "licence", { it.licence }),
    PARCOURS("Parcours", "parcours", { it.parcours }),
    ETABLISSEMENT_ORIGINE("Établissement d'origine", "etablissementOrigine", { it.etablissementOrigine }),
    MOY_L1("Moyenne L1", "moyL1", { it.moyL1 }),
    MOY_L2("Moyenne L2", "moyL2", { it.moyL2 }),
    MOY_L3("Moyenne L3", "moyL3", { it.moyL3 }),
    MENTION("Mention", "mention", { it.mention }),
    SESSION("Session", "session", { it.session }),
    NB_REDOUBLEMENTS("Nombre de redoublements", "nbRedoublements", { it.nbRedoublements }),
    ANNEE_OBTENTION("Année d'obtention de la licence", "anneeObtention", { it.anneeObtention });

    /** Vrai si le champ est rempli (un texte fait seulement d'espaces compte comme vide, comme sur le serveur). */
    fun estRempli(dossier: Dossier): Boolean = when (val valeur = lire(dossier)) {
        null -> false
        is String -> valeur.isNotBlank()
        else -> true
    }

    companion object {
        /** Champs de l'écran « Informations personnelles » (BF3). */
        val CHAMPS_INFOS_PERSONNELLES = listOf(CIN, DATE_NAISSANCE, LIEU_NAISSANCE, TELEPHONE, ADRESSE)

        /** Champs de l'écran « Parcours » (BF4). */
        val CHAMPS_PARCOURS = entries - CHAMPS_INFOS_PERSONNELLES.toSet()
    }
}
