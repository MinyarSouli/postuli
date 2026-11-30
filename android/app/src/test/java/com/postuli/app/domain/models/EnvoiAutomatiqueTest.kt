package com.postuli.app.domain.models

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Correctif 03 : envoi automatique au site de démonstration seulement pour « Éligible », explication donnée sinon ;
 * « Postuler » interdit pour « Non éligible » ; nouvelles offres signalées sauf « Non éligible ». Données FICTIVES.
 */
class EnvoiAutomatiqueTest {

    private fun jugement(
        statut: StatutEligibilite,
        verifications: List<VerificationCondition> = emptyList(),
        pieces: List<TypeDocument> = emptyList()
    ) = Jugement(
        ResultatEligibilite(statut, verifications, pieces),
        ResultatScore.Indisponible("test"),
        EstimationChances.Indisponible("test")
    )

    @Test
    fun `eligible - envoi automatique annonce`() {
        val texte = explicationEnvoiAutomatique(jugement(StatutEligibilite.ELIGIBLE))
        assertTrue(texte, texte.contains("envoyée automatiquement"))
        assertFalse(postulationInterdite(jugement(StatutEligibilite.ELIGIBLE)))
    }

    @Test
    fun `pieces manquantes - pas d'envoi, la piece est nommee`() {
        val texte = explicationEnvoiAutomatique(
            jugement(StatutEligibilite.PIECES_MANQUANTES, pieces = listOf(TypeDocument.CV, TypeDocument.RELEVE_L3))
        )
        assertTrue(texte, texte.startsWith("Pas d'envoi automatique : pièce manquante"))
        assertTrue(texte, texte.contains("CV") && texte.contains(TypeDocument.RELEVE_L3.libelle))
        assertFalse(postulationInterdite(jugement(StatutEligibilite.PIECES_MANQUANTES)))
    }

    @Test
    fun `a completer - pas d'envoi, la donnee a completer est nommee`() {
        val inconnue = VerificationCondition("Moyenne L3 minimale", ResultatVerification.INCONNUE, "Moyenne L3 absente.")
        val texte = explicationEnvoiAutomatique(jugement(StatutEligibilite.A_COMPLETER, listOf(inconnue)))
        assertTrue(texte, texte.contains("dossier est incomplet") && texte.contains("Moyenne L3 minimale"))
        assertFalse(postulationInterdite(jugement(StatutEligibilite.A_COMPLETER)))
    }

    @Test
    fun `non eligible - postuler interdit, avec la condition non remplie`() {
        val refus = VerificationCondition("Licence acceptée", ResultatVerification.NON_REMPLIE, "Ta licence n'est pas acceptée.")
        val nonEligible = jugement(StatutEligibilite.NON_ELIGIBLE, listOf(refus))
        val texte = explicationEnvoiAutomatique(nonEligible)
        assertTrue(texte, texte.contains("condition non remplie") && texte.contains("Ta licence n'est pas acceptée."))
        assertTrue(postulationInterdite(nonEligible))
    }

    @Test
    fun `dossier absent - pas d'envoi automatique, postuler reste possible`() {
        assertTrue(explicationEnvoiAutomatique(null).startsWith("Pas d'envoi automatique"))
        assertFalse(postulationInterdite(null))
    }

    @Test
    fun `nouvelle offre - signalee sauf non eligible, et seulement si conforme et ouverte`() {
        val offre = Offre(
            id = 1, titre = "Offre (fictive)", type = TypeOffre.MASTERE_PRO, domaine = "informatique",
            etablissement = Etablissement(1, "ISET Démo B (fictif)", "Tunis", null),
            nbPlaces = null, dateOuverture = null, dateLimite = null, statut = StatutOffre.OUVERTE
        )
        val dossier = Dossier(domaines = listOf("Informatique"))
        assertTrue(aSignaler(NouvelleOffre(offre, StatutEligibilite.ELIGIBLE), dossier))
        assertTrue(aSignaler(NouvelleOffre(offre, StatutEligibilite.A_COMPLETER), dossier))
        assertTrue(aSignaler(NouvelleOffre(offre, null), dossier))
        assertFalse(aSignaler(NouvelleOffre(offre, StatutEligibilite.NON_ELIGIBLE), dossier))
        assertFalse(aSignaler(NouvelleOffre(offre, StatutEligibilite.ELIGIBLE), Dossier(domaines = listOf("droit"))))
        assertFalse(aSignaler(NouvelleOffre(offre.copy(statut = StatutOffre.FERMEE), StatutEligibilite.ELIGIBLE), dossier))
    }
}
