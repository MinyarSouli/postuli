package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.MoyennesReleve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lecture des moyennes sur le texte d'un relevé (BF26). Les textes ressemblent à ce que l'OCR lit sur un relevé
 * (lignes coupées, accents, majuscules), mais tous les relevés, établissements et notes sont FICTIFS.
 */
class ExtraireMoyennesUseCaseTest {

    private val extraire = ExtraireMoyennesUseCase()

    @Test
    fun `releve d'une seule annee - la moyenne annuelle, pas celles des semestres ni des matieres`() {
        val texte = """
            RÉPUBLIQUE TUNISIENNE
            Institut fictif de test
            RELEVÉ DE NOTES
            Licence en informatique - 3ème année
            Année universitaire 2024/2025
            Algorithmique avancée 15,00 coef 2
            Moyenne semestre 1 : 13,20
            Moyenne semestre 2 : 14,10
            Moyenne annuelle : 13,65
            Décision : Admis
        """.trimIndent()
        assertEquals(MoyennesReleve(moyL3 = 13.65), extraire(texte))
    }

    @Test
    fun `releve recapitulatif - les trois annees`() {
        val texte = """
            Attestation de réussite (fictive)
            Moyenne L1 : 12,40
            Moyenne L2 : 12.95
            Moyenne L3 : 14,02
        """.trimIndent()
        assertEquals(MoyennesReleve(12.40, 12.95, 14.02), extraire(texte))
    }

    @Test
    fun `tableau par annee - annee en toutes lettres suivie de sa moyenne`() {
        val texte = """
            Année          Session        Moyenne   Résultat
            Première année 2022/2023      12,50     Admis
            Deuxième année 2023/2024      13,25     Admis
            Troisième année 2024/2025     14,75     Admis
        """.trimIndent()
        assertEquals(MoyennesReleve(12.50, 13.25, 14.75), extraire(texte))
    }

    @Test
    fun `format sur 20 et O lu a la place d'un zero`() {
        assertEquals(
            MoyennesReleve(moyL2 = 15.0),
            extraire("LICENCE 2\nMoyenne générale de l'année : 15/20")
        )
        assertEquals(
            MoyennesReleve(moyL3 = 13.5),
            extraire("Niveau 3\nMoyenne annuelle : 13,5O")
        )
    }

    @Test
    fun `moyenne d'un module puis moyenne annuelle - l'annuelle gagne, nombre hors de 0 a 20 ignore`() {
        val texte = """
            Licence 1
            Moyenne du module Analyse : 16,00
            Moyenne annuelle : 12,30
            Moyenne : 25,00
        """.trimIndent()
        assertEquals(MoyennesReleve(moyL1 = 12.30), extraire(texte))
    }

    @Test
    fun `texte illisible ou vide - rien n'est trouve, rien n'est invente`() {
        assertTrue(extraire("x#@ ~~ ;; ##\n1:: lorem ip5um ~~ %%").estVide)
        assertTrue(extraire("").estVide)
        // Une moyenne sans aucune année identifiable n'est rangée nulle part
        assertTrue(extraire("Moyenne générale : 13,40").estVide)
    }
}
