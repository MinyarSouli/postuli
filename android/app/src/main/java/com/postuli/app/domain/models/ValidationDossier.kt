package com.postuli.app.domain.models

import java.time.LocalDate

/**
 * Vérifie le dossier avant de l'enregistrer, avec les règles du serveur (PUT /dossier) :
 * un champ vide est accepté, mais une valeur fournie doit être valable. Vérifier ici évite qu'un envoi
 * fait plus tard, hors de la vue de l'étudiante, soit refusé.
 */
object ValidationDossier {
    private const val ANNEE_MIN = 1990

    /** Longueur maximale des textes, comme dans la base du serveur. */
    private val LONGUEUR_MAX = mapOf(
        ChampDossier.LIEU_NAISSANCE to 100,
        ChampDossier.TELEPHONE to 30,
        ChampDossier.ADRESSE to 255,
        ChampDossier.BAC_SECTION to 100,
        ChampDossier.LICENCE to 255,
        ChampDossier.PARCOURS to 255,
        ChampDossier.ETABLISSEMENT_ORIGINE to 255,
        ChampDossier.MENTION to 30,
        ChampDossier.SESSION to 30
    )

    /** Les erreurs trouvées, champ par champ (vide si tout est bon). */
    fun erreurs(dossier: Dossier, aujourdhui: LocalDate = LocalDate.now()): Map<ChampDossier, String> {
        val erreurs = mutableMapOf<ChampDossier, String>()

        dossier.cin?.let { if (!it.matches(Regex("\\d{8}"))) erreurs[ChampDossier.CIN] = "La CIN contient exactement 8 chiffres" }
        dossier.dateNaissance?.let {
            if (!it.isBefore(aujourdhui)) erreurs[ChampDossier.DATE_NAISSANCE] = "La date de naissance doit être passée"
        }
        listOf(
            ChampDossier.BAC_MOYENNE to dossier.bacMoyenne,
            ChampDossier.MOY_L1 to dossier.moyL1,
            ChampDossier.MOY_L2 to dossier.moyL2,
            ChampDossier.MOY_L3 to dossier.moyL3
        ).forEach { (champ, moyenne) ->
            if (moyenne != null && (moyenne < 0.0 || moyenne > 20.0)) erreurs[champ] = "Une moyenne est entre 0 et 20"
        }
        listOf(
            ChampDossier.BAC_ANNEE to dossier.bacAnnee,
            ChampDossier.ANNEE_OBTENTION to dossier.anneeObtention
        ).forEach { (champ, annee) ->
            if (annee != null && (annee < ANNEE_MIN || annee > aujourdhui.year)) {
                erreurs[champ] = "L'année est entre $ANNEE_MIN et ${aujourdhui.year}"
            }
        }
        dossier.nbRedoublements?.let { if (it < 0) erreurs[ChampDossier.NB_REDOUBLEMENTS] = "Ne peut pas être négatif" }
        LONGUEUR_MAX.forEach { (champ, max) ->
            val texte = champ.lire(dossier) as? String
            if (texte != null && texte.length > max) erreurs[champ] = "$max caractères maximum"
        }
        return erreurs
    }
}
