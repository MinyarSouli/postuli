package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.EstimationChances
import com.postuli.app.domain.models.NiveauChances
import com.postuli.app.domain.models.ResultatScore
import com.postuli.app.domain.models.StatutEligibilite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Chances (BF14) : fortes ≥ seuil + 1 ; moyennes de seuil − 1 (compris) à seuil + 1 (non compris) ;
 * faibles < seuil − 1 ; « estimation indisponible » sans seuil. Seuil FICTIF de 13.
 */
class EstimerChancesUseCaseTest {

    private val estimer = EstimerChancesUseCase()
    private val seuil = 13.0

    private fun niveau(score: Double, statut: StatutEligibilite = StatutEligibilite.ELIGIBLE): NiveauChances =
        (estimer(ResultatScore.Calcule(score, ""), seuil, statut) as EstimationChances.Estimee).niveau

    @Test
    fun `fortes a partir de seuil + 1 compris`() {
        assertEquals(NiveauChances.FORTES, niveau(14.0))
        assertEquals(NiveauChances.FORTES, niveau(16.5))
    }

    @Test
    fun `moyennes juste sous seuil + 1 et a seuil - 1 compris`() {
        assertEquals(NiveauChances.MOYENNES, niveau(13.99))
        assertEquals(NiveauChances.MOYENNES, niveau(13.0))
        assertEquals(NiveauChances.MOYENNES, niveau(12.0))
    }

    @Test
    fun `faibles sous seuil - 1`() {
        assertEquals(NiveauChances.FAIBLES, niveau(11.99))
        assertEquals(NiveauChances.FAIBLES, niveau(8.0))
    }

    @Test
    fun `seuil inconnu - estimation indisponible`() {
        val resultat = estimer(ResultatScore.Calcule(15.0, ""), null, StatutEligibilite.ELIGIBLE)
        assertTrue((resultat as EstimationChances.Indisponible).raison.startsWith("Estimation indisponible"))
    }

    @Test
    fun `score indisponible - estimation indisponible`() {
        val resultat = estimer(ResultatScore.Indisponible("formule vide"), seuil, StatutEligibilite.ELIGIBLE)
        assertTrue(resultat is EstimationChances.Indisponible)
    }

    @Test
    fun `non eligible - pas d'estimation`() {
        val resultat = estimer(ResultatScore.Calcule(18.0, ""), seuil, StatutEligibilite.NON_ELIGIBLE)
        assertTrue(resultat is EstimationChances.Indisponible)
    }

    @Test
    fun `pieces manquantes ou a completer - estimation donnee si le score est calcule`() {
        assertEquals(NiveauChances.FORTES, niveau(14.0, StatutEligibilite.PIECES_MANQUANTES))
        assertEquals(NiveauChances.FAIBLES, niveau(10.0, StatutEligibilite.A_COMPLETER))
    }

    @Test
    fun `seuil decimal - les bornes sont arrondies a 2 decimales`() {
        // Seuil 12,7 : seuil + 1 = 13,7 (et non 13,699999...) → 13,7 donne « fortes »
        val resultat = estimer(ResultatScore.Calcule(13.7, ""), 12.7, StatutEligibilite.ELIGIBLE)
        assertEquals(NiveauChances.FORTES, (resultat as EstimationChances.Estimee).niveau)
    }
}
