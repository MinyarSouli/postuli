package com.postuli.app.data.sync

import androidx.work.WorkInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Relance des envois au retour du serveur : seul un envoi qui ATTEND après un échec est remplacé
 * (relancé tout de suite) ; un envoi en cours n'est jamais coupé.
 */
class SyncWorkerTest {

    @Test
    fun enAttenteApresUnEchec_estRemplace() {
        assertTrue(SyncWorker.estEnPauseApresEchec(WorkInfo.State.ENQUEUED, essais = 2))
    }

    @Test
    fun enAttenteDuPremierEssai_estGarde() {
        // Pas encore essayé (il attend le réseau) : on ajoute derrière, rien à relancer
        assertFalse(SyncWorker.estEnPauseApresEchec(WorkInfo.State.ENQUEUED, essais = 0))
    }

    @Test
    fun envoiEnCours_nEstJamaisCoupe() {
        assertFalse(SyncWorker.estEnPauseApresEchec(WorkInfo.State.RUNNING, essais = 3))
    }
}
