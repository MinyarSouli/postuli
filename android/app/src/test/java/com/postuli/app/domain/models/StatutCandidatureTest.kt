package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Transitions de statut permises à l'étudiante (section 10, mêmes règles que PATCH /candidatures/{id}/statut). */
class StatutCandidatureTest {

    @Test
    fun `a envoyer - seulement declarer l'envoi`() {
        assertEquals(listOf(StatutCandidature.ENVOYEE_DECLAREE), StatutCandidature.A_ENVOYER.transitionsEtudiante)
        assertFalse(StatutCandidature.A_ENVOYER.peutPasserA(StatutCandidature.EN_ETUDE))
    }

    @Test
    fun `l'etudiante ne pose jamais ENVOYEE_CONFIRMEE`() {
        StatutCandidature.entries.forEach { depart ->
            assertFalse(depart.peutPasserA(StatutCandidature.ENVOYEE_CONFIRMEE))
        }
    }

    @Test
    fun `apres l'envoi - en etude, acceptee, refusee ou liste d'attente`() {
        val suite = listOf(
            StatutCandidature.EN_ETUDE, StatutCandidature.ACCEPTEE, StatutCandidature.REFUSEE, StatutCandidature.LISTE_ATTENTE
        )
        assertEquals(suite, StatutCandidature.ENVOYEE_DECLAREE.transitionsEtudiante)
        assertEquals(suite, StatutCandidature.ENVOYEE_CONFIRMEE.transitionsEtudiante)
        assertTrue(StatutCandidature.LISTE_ATTENTE.peutPasserA(StatutCandidature.ACCEPTEE))
        assertTrue(StatutCandidature.EN_ETUDE.peutPasserA(StatutCandidature.LISTE_ATTENTE))
    }

    @Test
    fun `acceptee et refusee sont finales`() {
        assertTrue(StatutCandidature.ACCEPTEE.estFinal)
        assertTrue(StatutCandidature.REFUSEE.estFinal)
        assertFalse(StatutCandidature.REFUSEE.peutPasserA(StatutCandidature.EN_ETUDE))
    }

    @Test
    fun `code inconnu de l'API - null`() {
        assertEquals(null, StatutCandidature.depuis("ARCHIVEE"))
        assertEquals(StatutCandidature.EN_ETUDE, StatutCandidature.depuis("EN_ETUDE"))
    }
}
