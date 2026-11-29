package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Test

/** Classement par score (BF15). Offres FICTIVES, arrivées dans l'ordre de leur date limite (id croissant). */
class ClassementOffresTest {

    private fun offreJugee(id: Long, statut: StatutEligibilite?, score: Double?): OffreJugee {
        val offre = Offre(
            id = id, titre = "Offre $id (fictive)", type = null, domaine = null,
            etablissement = Etablissement(1, "Établissement fictif", "Ville fictive", null),
            nbPlaces = null, dateOuverture = null, dateLimite = null, statut = null
        )
        val jugement = statut?.let {
            Jugement(
                eligibilite = ResultatEligibilite(it, emptyList(), emptyList()),
                score = score?.let { s -> ResultatScore.Calcule(s, "") } ?: ResultatScore.Indisponible("test"),
                chances = EstimationChances.Indisponible("test")
            )
        }
        return OffreJugee(offre, jugement)
    }

    @Test
    fun `eligibles par score decroissant, puis eligibles sans score, puis les autres dans l'ordre d'origine`() {
        val offres = listOf(
            offreJugee(1, StatutEligibilite.NON_ELIGIBLE, 18.0),
            offreJugee(2, StatutEligibilite.ELIGIBLE, 12.0),
            offreJugee(3, null, null),
            offreJugee(4, StatutEligibilite.PIECES_MANQUANTES, 15.0),
            offreJugee(5, StatutEligibilite.ELIGIBLE, null),
            offreJugee(6, StatutEligibilite.A_COMPLETER, 16.0),
            offreJugee(7, StatutEligibilite.ELIGIBLE, 14.0)
        )
        val ordre = classerParScore(offres).map { it.offre.id }
        assertEquals(listOf(4L, 7L, 2L, 5L, 1L, 3L, 6L), ordre)
    }

    @Test
    fun `a score egal, l'ordre d'origine (date limite) est garde`() {
        val offres = listOf(
            offreJugee(1, StatutEligibilite.ELIGIBLE, 13.0),
            offreJugee(2, StatutEligibilite.ELIGIBLE, 13.0)
        )
        assertEquals(listOf(1L, 2L), classerParScore(offres).map { it.offre.id })
    }
}
