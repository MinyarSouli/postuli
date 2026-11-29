package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Validation du dossier avant enregistrement (règles de PUT /dossier). Données de test fictives. */
class ValidationDossierTest {

    private val aujourdhui = LocalDate.of(2026, 11, 29)

    @Test
    fun `un dossier vide est accepte`() {
        assertTrue(ValidationDossier.erreurs(Dossier(), aujourdhui).isEmpty())
    }

    @Test
    fun `la CIN doit contenir exactement 8 chiffres`() {
        assertNull(ValidationDossier.erreurs(Dossier(cin = "01234567"), aujourdhui)[ChampDossier.CIN])
        assertTrue(ChampDossier.CIN in ValidationDossier.erreurs(Dossier(cin = "1234567"), aujourdhui))
        assertTrue(ChampDossier.CIN in ValidationDossier.erreurs(Dossier(cin = "1234567A"), aujourdhui))
    }

    @Test
    fun `les moyennes sont entre 0 et 20 bornes comprises`() {
        val erreurs = ValidationDossier.erreurs(Dossier(moyL1 = 0.0, moyL2 = 20.0, moyL3 = 20.5, bacMoyenne = -1.0), aujourdhui)
        assertEquals(setOf(ChampDossier.MOY_L3, ChampDossier.BAC_MOYENNE), erreurs.keys)
    }

    @Test
    fun `annees entre 1990 et l'annee en cours, date de naissance passee, redoublements positifs`() {
        val erreurs = ValidationDossier.erreurs(
            Dossier(
                bacAnnee = 1989,
                anneeObtention = 2027,
                dateNaissance = aujourdhui,
                nbRedoublements = -1
            ),
            aujourdhui
        )
        assertEquals(
            setOf(ChampDossier.BAC_ANNEE, ChampDossier.ANNEE_OBTENTION, ChampDossier.DATE_NAISSANCE, ChampDossier.NB_REDOUBLEMENTS),
            erreurs.keys
        )
        assertTrue(ValidationDossier.erreurs(Dossier(bacAnnee = 1990, anneeObtention = 2026), aujourdhui).isEmpty())
    }

    @Test
    fun `les textes trop longs sont refuses`() {
        val erreurs = ValidationDossier.erreurs(Dossier(telephone = "1".repeat(31)), aujourdhui)
        assertEquals(setOf(ChampDossier.TELEPHONE), erreurs.keys)
    }
}
