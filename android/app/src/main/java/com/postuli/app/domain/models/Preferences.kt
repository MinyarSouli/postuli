package com.postuli.app.domain.models

/**
 * Une offre correspond-elle aux préférences de l'étudiante (BF22) ? Même règle que le serveur
 * (CorrespondancePreferences) : au moins une préférence renseignée ; chaque liste remplie (domaines, types, villes)
 * doit contenir la valeur de l'offre ; une liste vide ne filtre pas ; majuscules ignorées.
 * Le serveur s'arrête là ; le téléphone ajoute l'éligibilité (voir aSignaler).
 */
fun correspondAuxPreferences(offre: Offre, dossier: Dossier): Boolean {
    if (dossier.domaines.isEmpty() && dossier.typesSouhaites.isEmpty() && dossier.villes.isEmpty()) return false
    val domaineOk = dossier.domaines.isEmpty() || dossier.domaines.any { it.trim().equals(offre.domaine?.trim(), ignoreCase = true) }
    val typeOk = dossier.typesSouhaites.isEmpty() || offre.type in dossier.typesSouhaites
    val villeOk = dossier.villes.isEmpty() ||
        dossier.villes.any { it.trim().equals(offre.etablissement.ville.trim(), ignoreCase = true) }
    return domaineOk && typeOk && villeOk
}

/** Une nouvelle offre à signaler, avec le verdict du juge (null si le détail de l'offre n'a pas pu être lu). */
data class NouvelleOffre(val offre: Offre, val eligibilite: StatutEligibilite?)

/**
 * Notification locale d'une nouvelle offre (correctif 03) : ouverte à la candidature, conforme aux préférences
 * ET pas « Non éligible » selon le juge. Pièces manquantes, À compléter ou verdict inconnu : signalée quand même,
 * l'étudiante peut encore agir.
 */
fun aSignaler(nouvelle: NouvelleOffre, dossier: Dossier): Boolean =
    nouvelle.offre.peutPostuler() && correspondAuxPreferences(nouvelle.offre, dossier) &&
        nouvelle.eligibilite != StatutEligibilite.NON_ELIGIBLE
