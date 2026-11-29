package com.postuli.app.domain.models

/**
 * Une offre correspond-elle aux préférences de l'étudiante (BF22) ? Même règle que le serveur
 * (CorrespondancePreferences) : au moins une préférence renseignée ; chaque liste remplie (domaines, types, villes)
 * doit contenir la valeur de l'offre ; une liste vide ne filtre pas ; majuscules ignorées.
 * L'éligibilité n'entre pas en compte : elle s'affiche à l'ouverture de l'offre.
 */
fun correspondAuxPreferences(offre: Offre, dossier: Dossier): Boolean {
    if (dossier.domaines.isEmpty() && dossier.typesSouhaites.isEmpty() && dossier.villes.isEmpty()) return false
    val domaineOk = dossier.domaines.isEmpty() || dossier.domaines.any { it.trim().equals(offre.domaine?.trim(), ignoreCase = true) }
    val typeOk = dossier.typesSouhaites.isEmpty() || offre.type in dossier.typesSouhaites
    val villeOk = dossier.villes.isEmpty() ||
        dossier.villes.any { it.trim().equals(offre.etablissement.ville.trim(), ignoreCase = true) }
    return domaineOk && typeOk && villeOk
}
