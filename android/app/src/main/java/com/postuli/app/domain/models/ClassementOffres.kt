package com.postuli.app.domain.models

/**
 * Classement des offres par score (BF15) :
 * 1. les offres dont les conditions sont remplies (Éligible, Pièces manquantes), score le plus haut d'abord ;
 * 2. celles-là encore, mais sans score calculable ;
 * 3. toutes les autres (non éligibles, à compléter, pas encore jugées).
 * Le tri est stable : à score égal, et dans les groupes 2 et 3, l'ordre d'arrivée (date limite) est gardé.
 */
fun classerParScore(offres: List<OffreJugee>): List<OffreJugee> {
    val (accessibles, autres) = offres.partition { it.jugement?.eligibilite?.statut?.conditionsRemplies == true }
    val (avecScore, sansScore) = accessibles.partition { it.jugement?.valeurScore != null }
    return avecScore.sortedByDescending { it.jugement?.valeurScore } + sansScore + autres
}
