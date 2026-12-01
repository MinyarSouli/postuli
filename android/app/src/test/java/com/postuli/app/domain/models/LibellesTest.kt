package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Noms de domaines et de villes sans doublon d'écriture, ville de l'offre dans le filtre (correctif 06). */
class LibellesTest {

    @Test
    fun `cle - majuscules, accents et espaces ignores`() {
        assertEquals("genie civil", cleLibelle("  Génie   CIVIL "))
        assertTrue(memeLibelle("Kébili", "kebili"))
        assertFalse(memeLibelle("gestion", "finance"))
        assertFalse(memeLibelle(null, "gestion"))
    }

    @Test
    fun `listes - une seule ecriture par nom, la premiere, triees, vides retirees`() {
        assertEquals(
            listOf("Génie civil", "informatique", "Sfax"),
            libellesDistincts(listOf("informatique", "Sfax", "Informatique ", "  ", null, "Génie  civil", "GENIE CIVIL"))
        )
    }

    @Test
    fun `filtre par ville - ville de l'offre, pas celle de l'etablissement`() {
        val offre = Offre(
            id = 1, titre = "Offre (fictive)", type = TypeOffre.MASTERE_PRO, domaine = "Informatique",
            etablissement = Etablissement(1, "ISET Démo B (fictif)", "Tunis", null),
            nbPlaces = null, dateOuverture = null, dateLimite = null, statut = StatutOffre.OUVERTE, ville = "Sfax"
        )
        val aujourdhui = LocalDate.of(2026, 12, 1)
        assertTrue(FiltresOffres(ville = "sfax", domaine = "INFORMATIQUE").accepte(offre, aujourdhui))
        assertFalse(FiltresOffres(ville = "Tunis").accepte(offre, aujourdhui))
    }

    @Test
    fun `domaines de base proposes dans les preferences`() {
        assertEquals(13, DOMAINES_DE_BASE.size)
        assertEquals(13, libellesDistincts(DOMAINES_DE_BASE + listOf("Informatique")).size)
    }
}
