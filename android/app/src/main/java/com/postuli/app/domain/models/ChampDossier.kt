package com.postuli.app.domain.models

/**
 * Les 18 champs obligatoires du dossier (mêmes que la complétude du serveur), avec leur libellé
 * et la façon de lire leur valeur. Sert à la complétude (champs manquants) et à la validation (erreurs).
 */
enum class ChampDossier(val libelle: String, val lire: (Dossier) -> Any?) {
    CIN("CIN", { it.cin }),
    DATE_NAISSANCE("Date de naissance", { it.dateNaissance }),
    LIEU_NAISSANCE("Lieu de naissance", { it.lieuNaissance }),
    TELEPHONE("Téléphone", { it.telephone }),
    ADRESSE("Adresse", { it.adresse }),
    BAC_SECTION("Section du bac", { it.bacSection }),
    BAC_ANNEE("Année du bac", { it.bacAnnee }),
    BAC_MOYENNE("Moyenne du bac", { it.bacMoyenne }),
    LICENCE("Licence", { it.licence }),
    PARCOURS("Parcours", { it.parcours }),
    ETABLISSEMENT_ORIGINE("Établissement d'origine", { it.etablissementOrigine }),
    MOY_L1("Moyenne L1", { it.moyL1 }),
    MOY_L2("Moyenne L2", { it.moyL2 }),
    MOY_L3("Moyenne L3", { it.moyL3 }),
    MENTION("Mention", { it.mention }),
    SESSION("Session", { it.session }),
    NB_REDOUBLEMENTS("Nombre de redoublements", { it.nbRedoublements }),
    ANNEE_OBTENTION("Année d'obtention de la licence", { it.anneeObtention });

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
