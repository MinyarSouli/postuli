package com.postuli.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quand afficher « Hors ligne », et quand relancer la mise à jour au retour du réseau. */
class EtatsEcranTest {

    private val erreur = "Impossible de joindre le serveur."

    @Test
    fun horsLigne_sansReseau_memeSansErreur() {
        // Cache récent : aucune mise à jour tentée, mais le téléphone est en mode avion
        assertTrue(estHorsLigne(reseauDisponible = false, erreurMiseAJour = ""))
    }

    @Test
    fun horsLigne_reseauMaisServeurInjoignable() {
        assertTrue(estHorsLigne(reseauDisponible = true, erreurMiseAJour = erreur))
    }

    @Test
    fun enLigne_reseauEtMiseAJourReussie() {
        assertFalse(estHorsLigne(reseauDisponible = true, erreurMiseAJour = ""))
    }

    @Test
    fun retourDuReseau_apresUnEchec_onReessaie() {
        assertTrue(reessayerAuRetourDuReseau(reseauAvant = false, reseauMaintenant = true, erreurMiseAJour = erreur))
    }

    @Test
    fun retourDuReseau_sansEchec_rienAFaire() {
        assertFalse(reessayerAuRetourDuReseau(reseauAvant = false, reseauMaintenant = true, erreurMiseAJour = ""))
    }

    @Test
    fun perteDuReseau_rienAFaire() {
        assertFalse(reessayerAuRetourDuReseau(reseauAvant = true, reseauMaintenant = false, erreurMiseAJour = erreur))
    }
}
