package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Test

/** Décisions des établissements à notifier (correctif 06). Candidatures FICTIVES. */
class DecisionsTest {

    private fun candidature(offreId: Long, statut: StatutCandidature, demande: StatutCandidature? = null) = Candidature(
        offreId = offreId, serveurId = offreId, offreTitre = "Mastère $offreId (fictif)", etablissement = "ISET Démo B (fictif)",
        dateLimite = null, statut = statut, statutDemande = demande, scoreCalcule = null, dateEnvoi = null,
        syncStatus = SyncStatus.SYNCED, messageErreur = null
    )

    @Test
    fun `passage a acceptee, refusee ou liste d'attente - notifie`() {
        val locales = listOf(
            candidature(1, StatutCandidature.ENVOYEE_CONFIRMEE),
            candidature(2, StatutCandidature.EN_ETUDE),
            candidature(3, StatutCandidature.LISTE_ATTENTE)
        )
        val serveur = listOf(
            candidature(1, StatutCandidature.ACCEPTEE),
            candidature(2, StatutCandidature.LISTE_ATTENTE),
            candidature(3, StatutCandidature.REFUSEE)
        )
        assertEquals(listOf(1L, 2L, 3L), decisionsANotifier(locales, serveur).map { it.offreId })
    }

    @Test
    fun `rien a notifier - meme statut, autre statut, candidature inconnue, statut demande par l'etudiante`() {
        val locales = listOf(
            candidature(1, StatutCandidature.ACCEPTEE),
            candidature(2, StatutCandidature.A_ENVOYER),
            candidature(4, StatutCandidature.ENVOYEE_DECLAREE, demande = StatutCandidature.REFUSEE)
        )
        val serveur = listOf(
            candidature(1, StatutCandidature.ACCEPTEE),
            candidature(2, StatutCandidature.ENVOYEE_CONFIRMEE),
            candidature(3, StatutCandidature.ACCEPTEE),
            candidature(4, StatutCandidature.REFUSEE)
        )
        assertEquals(emptyList<Candidature>(), decisionsANotifier(locales, serveur))
    }
}
