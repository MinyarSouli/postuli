package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Postuler (BF16, BF17) et avertissement des dates limites (BF19). Offres et candidatures FICTIVES,
 * « aujourd'hui » fixé au 29/11/2026.
 */
class PostulationTest {

    private val aujourdhui = LocalDate.of(2026, 11, 29)

    // --- Offre ouverte à la candidature ---

    @Test
    fun `on postule a une offre ouverte, ouverture atteinte, date limite non depassee`() {
        assertTrue(peutPostuler(StatutOffre.OUVERTE, aujourdhui, aujourdhui, aujourdhui))
        assertTrue(peutPostuler(StatutOffre.OUVERTE, null, null, aujourdhui))
    }

    @Test
    fun `on ne postule pas a une offre fermee, pas encore ouverte ou depassee`() {
        assertFalse(peutPostuler(StatutOffre.FERMEE, null, null, aujourdhui))
        assertFalse(peutPostuler(StatutOffre.OUVERTE, aujourdhui.plusDays(1), null, aujourdhui))
        assertFalse(peutPostuler(StatutOffre.OUVERTE, null, aujourdhui.minusDays(1), aujourdhui))
        assertFalse(peutPostuler(null, null, null, aujourdhui))
    }

    // --- Candidature groupée ---

    private fun offreJugee(id: Long, domaine: String, statut: StatutEligibilite?, score: Double? = 12.0, ouverte: Boolean = true) =
        OffreJugee(
            offre = Offre(
                id = id, titre = "Offre $id (fictive)", type = null, domaine = domaine,
                etablissement = Etablissement(1, "Établissement fictif", "Ville fictive", null),
                nbPlaces = null, dateOuverture = null, dateLimite = null,
                statut = if (ouverte) StatutOffre.OUVERTE else StatutOffre.FERMEE
            ),
            jugement = statut?.let {
                Jugement(
                    ResultatEligibilite(it, emptyList(), emptyList()),
                    score?.let { s -> ResultatScore.Calcule(s, "") } ?: ResultatScore.Indisponible("test"),
                    EstimationChances.Indisponible("test")
                )
            }
        )

    private val offres = listOf(
        offreJugee(1, "Informatique", StatutEligibilite.ELIGIBLE),
        offreJugee(2, "informatique", StatutEligibilite.PIECES_MANQUANTES),
        offreJugee(3, "Informatique", StatutEligibilite.NON_ELIGIBLE),
        offreJugee(4, "Informatique", StatutEligibilite.A_COMPLETER),
        offreJugee(5, "Informatique", StatutEligibilite.ELIGIBLE, ouverte = false),
        offreJugee(6, "Informatique", null),
        offreJugee(7, "Gestion", StatutEligibilite.ELIGIBLE),
        offreJugee(8, "Informatique", StatutEligibilite.ELIGIBLE)
    )

    @Test
    fun `groupee - conditions remplies, ouvertes, pas encore postulees, domaine sans majuscules`() {
        val choisies = offresPourCandidatureGroupee(offres, "INFORMATIQUE", dejaPostulees = setOf(8L), aujourdhui = aujourdhui)
        assertEquals(listOf(1L, 2L), choisies.map { it.offre.id })
    }

    @Test
    fun `domaines proposes - seulement ceux qui ont au moins une offre`() {
        val domaines = domainesPourCandidatureGroupee(offres, dejaPostulees = setOf(7L), aujourdhui = aujourdhui)
        assertEquals(listOf("Informatique"), domaines)
    }

    @Test
    fun `score envoye - celui du juge, jamais negatif ni invente`() {
        assertEquals(12.0, scoreAEnvoyer(offres[0].jugement)!!, 0.0)
        assertNull(scoreAEnvoyer(offreJugee(9, "X", StatutEligibilite.ELIGIBLE, score = -0.5).jugement))
        assertNull(scoreAEnvoyer(offreJugee(10, "X", StatutEligibilite.ELIGIBLE, score = null).jugement))
        assertNull(scoreAEnvoyer(null))
    }

    // --- Avertissement de date limite (BF19) ---

    private fun candidature(
        offreId: Long,
        dateLimite: LocalDate?,
        statut: StatutCandidature = StatutCandidature.A_ENVOYER,
        statutDemande: StatutCandidature? = null,
        syncStatus: SyncStatus = SyncStatus.SYNCED
    ) = Candidature(
        offreId = offreId, serveurId = offreId, offreTitre = "Offre $offreId (fictive)", etablissement = "Établissement fictif",
        dateLimite = dateLimite, statut = statut, statutDemande = statutDemande, scoreCalcule = null, dateEnvoi = null,
        syncStatus = syncStatus, messageErreur = null
    )

    @Test
    fun `urgentes - a envoyer, de aujourd'hui a J+3 compris`() {
        val liste = listOf(
            candidature(1, aujourdhui),
            candidature(2, aujourdhui.plusDays(3)),
            candidature(3, aujourdhui.plusDays(4)),
            candidature(4, aujourdhui.minusDays(1)),
            candidature(5, null)
        )
        assertEquals(listOf(1L, 2L), candidaturesUrgentes(liste, aujourdhui).map { it.offreId })
    }

    @Test
    fun `urgentes - pas les envoyees, ni celles dont l'envoi est declare, ni les refusees`() {
        val liste = listOf(
            candidature(1, aujourdhui, statut = StatutCandidature.ENVOYEE_DECLAREE),
            candidature(2, aujourdhui, statutDemande = StatutCandidature.ENVOYEE_DECLAREE, syncStatus = SyncStatus.PENDING),
            candidature(3, aujourdhui, syncStatus = SyncStatus.FAILED),
            candidature(4, aujourdhui.plusDays(1), syncStatus = SyncStatus.PENDING)
        )
        assertEquals(listOf(4L), candidaturesUrgentes(liste, aujourdhui).map { it.offreId })
    }
}
