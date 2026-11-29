package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.ResultatScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Calcul du score (BF13, section 10) : (L1 × c1 + L2 × c2 + L3 × c3) / diviseur, puis + bonus − malus,
 * arrondi à 2 décimales. Formules et moyennes FICTIVES (données de test).
 */
class CalculerScoreUseCaseTest {

    private val calculer = CalculerScoreUseCase()

    /** Même formule que l'offre fictive n° 1 du jeu de données. */
    private val formuleOffre1: Map<String, Any> = mapOf(
        "moy_l1" to 1.0, "moy_l2" to 1.0, "moy_l3" to 2.0, "diviseur" to 4.0,
        "bonus_mention" to mapOf("AB" to 0.5, "B" to 1.0, "TB" to 1.5),
        "malus_redoublement" to 1.0
    )

    private val dossier = Dossier(moyL1 = 12.0, moyL2 = 13.0, moyL3 = 14.0, mention = "AB", nbRedoublements = 1)

    private fun valeur(resultat: ResultatScore): Double = (resultat as ResultatScore.Calcule).valeur

    private fun raison(resultat: ResultatScore): String = (resultat as ResultatScore.Indisponible).raison

    @Test
    fun `formule complete - bonus et malus ajoutes apres la division`() {
        // (12 + 13 + 14 × 2) / 4 = 13,25 ; + 0,5 (AB) ; − 1 × 1 = 12,75
        assertEquals(12.75, valeur(calculer(formuleOffre1, dossier)), 0.0)
    }

    @Test
    fun `mention absente de la table des bonus - aucun bonus`() {
        val resultat = calculer(formuleOffre1, dossier.copy(mention = "P", nbRedoublements = 0))
        assertEquals(13.25, valeur(resultat), 0.0)
    }

    @Test
    fun `le code de mention est compare sans tenir compte des majuscules`() {
        val resultat = calculer(formuleOffre1, dossier.copy(mention = "tb", nbRedoublements = 0))
        assertEquals(14.75, valeur(resultat), 0.0)
    }

    @Test
    fun `malus multiplie par le nombre de redoublements`() {
        val resultat = calculer(formuleOffre1, dossier.copy(mention = "P", nbRedoublements = 2))
        assertEquals(11.25, valeur(resultat), 0.0)
    }

    @Test
    fun `score arrondi a 2 decimales`() {
        // (12 + 13 + 13) / 3 = 12,666... → 12,67
        val formule: Map<String, Any> = mapOf("moy_l1" to 1.0, "moy_l2" to 1.0, "moy_l3" to 1.0, "diviseur" to 3.0)
        assertEquals(12.67, valeur(calculer(formule, Dossier(moyL1 = 12.0, moyL2 = 13.0, moyL3 = 13.0))), 0.0)
    }

    @Test
    fun `les nombres entiers du JSON sont acceptes`() {
        val formule: Map<String, Any> = mapOf("moy_l3" to 1, "diviseur" to 1)
        assertEquals(14.0, valeur(calculer(formule, Dossier(moyL3 = 14.0))), 0.0)
    }

    @Test
    fun `une moyenne a coefficient nul n'est pas necessaire`() {
        val formule: Map<String, Any> = mapOf("moy_l1" to 0.0, "moy_l3" to 1.0, "diviseur" to 1.0)
        assertEquals(14.0, valeur(calculer(formule, Dossier(moyL1 = null, moyL3 = 14.0))), 0.0)
    }

    @Test
    fun `moyenne manquante - score indisponible avec la liste de ce qu'il faut completer`() {
        val resultat = calculer(formuleOffre1, dossier.copy(moyL3 = null, mention = null))
        assertTrue(raison(resultat).contains("moyenne L3"))
        assertTrue(raison(resultat).contains("mention"))
    }

    @Test
    fun `redoublements manquants alors que la formule a un malus - score indisponible`() {
        val resultat = calculer(formuleOffre1, dossier.copy(nbRedoublements = null))
        assertTrue(raison(resultat).contains("redoublements"))
    }

    @Test
    fun `formule vide - score indisponible`() {
        assertTrue(raison(calculer(emptyMap(), dossier)).contains("non publiée"))
    }

    @Test
    fun `diviseur absent ou nul - score indisponible`() {
        val sansDiviseur: Map<String, Any> = mapOf("moy_l3" to 1.0)
        val diviseurNul: Map<String, Any> = mapOf("moy_l3" to 1.0, "diviseur" to 0.0)
        assertTrue(raison(calculer(sansDiviseur, dossier)).contains("diviseur"))
        assertTrue(raison(calculer(diviseurNul, dossier)).contains("diviseur"))
    }

    @Test
    fun `cle inconnue - score indisponible plutot qu'un score faux`() {
        val formule: Map<String, Any> = mapOf("moy_l3" to 1.0, "diviseur" to 1.0, "moy_bac" to 1.0)
        assertTrue(raison(calculer(formule, dossier)).contains("moy_bac"))
    }
}
