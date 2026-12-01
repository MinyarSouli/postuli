package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Règles des notifications locales (phase 16) : préférences (BF22, même règle que le serveur) et paliers des
 * rappels J − 3 / J − 1 (BF23). Données FICTIVES, « aujourd'hui » = 29/11/2026.
 */
class NotificationsTest {

    private val aujourdhui = LocalDate.of(2026, 11, 29)

    private val offre = Offre(
        id = 1, titre = "Offre (fictive)", type = TypeOffre.MASTERE_PRO, domaine = "Informatique",
        etablissement = Etablissement(1, "Établissement fictif", "Nabeul", null),
        nbPlaces = null, dateOuverture = null, dateLimite = null, statut = StatutOffre.OUVERTE
    )

    @Test
    fun `preferences - aucune preference, pas de notification`() {
        assertFalse(correspondAuxPreferences(offre, Dossier()))
    }

    @Test
    fun `preferences - domaine obligatoire, types et villes - liste vide ne filtre pas`() {
        assertTrue(correspondAuxPreferences(offre, Dossier(domaines = listOf("informatique"), villes = listOf(" NABEUL "))))
        assertTrue(correspondAuxPreferences(offre, Dossier(domaines = listOf("INFORMATIQUE"))))
        // Correctif 06 : sans domaine choisi, pas de notification, même si le type correspond
        assertFalse(correspondAuxPreferences(offre, Dossier(typesSouhaites = listOf(TypeOffre.MASTERE_PRO))))
        assertFalse(correspondAuxPreferences(offre, Dossier(domaines = listOf("informatique"), typesSouhaites = listOf(TypeOffre.INGENIEUR))))
        assertFalse(correspondAuxPreferences(offre, Dossier(domaines = listOf("informatique"), villes = listOf("Tunis"))))
    }

    @Test
    fun `preferences - nouveau domaine notifie seulement s'il a ete ajoute, ville de l'offre, accents ignores`() {
        val reseaux = offre.copy(domaine = "Réseaux et télécommunications", ville = "Kébili")
        assertFalse(correspondAuxPreferences(reseaux, Dossier(domaines = listOf("informatique"))))
        assertTrue(correspondAuxPreferences(reseaux, Dossier(domaines = listOf("reseaux et telecommunications"))))
        assertTrue(correspondAuxPreferences(reseaux, Dossier(domaines = listOf("Réseaux et télécommunications"), villes = listOf("kebili"))))
        assertFalse(correspondAuxPreferences(reseaux, Dossier(domaines = listOf("Réseaux et télécommunications"), villes = listOf("Nabeul"))))
    }

    private fun candidature(offreId: Long, joursRestants: Long?, statut: StatutCandidature = StatutCandidature.A_ENVOYER) =
        Candidature(
            offreId = offreId, serveurId = offreId, offreTitre = "Offre $offreId (fictive)", etablissement = "Établissement fictif",
            dateLimite = joursRestants?.let { aujourdhui.plusDays(it) }, statut = statut, statutDemande = null,
            scoreCalcule = null, dateEnvoi = null, syncStatus = SyncStatus.SYNCED, messageErreur = null
        )

    @Test
    fun `rappels - palier 3 pour 3 ou 2 jours, palier 1 pour 1 ou 0 jour`() {
        val liste = listOf(candidature(1, 3), candidature(2, 2), candidature(3, 1), candidature(4, 0))
        val paliers = rappelsDus(liste, aujourdhui).associate { it.candidature.offreId to it.palier }
        assertEquals(mapOf(1L to 3, 2L to 3, 3L to 1, 4L to 1), paliers)
    }

    @Test
    fun `rappels - rien avant J-3, apres la date limite, ni pour une candidature deja envoyee`() {
        val liste = listOf(
            candidature(1, 4),
            candidature(2, -1),
            candidature(3, null),
            candidature(4, 1, statut = StatutCandidature.ENVOYEE_DECLAREE)
        )
        assertTrue(rappelsDus(liste, aujourdhui).isEmpty())
    }
}
