package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Complétude du dossier : mêmes règles que le serveur (18 champs + 7 pièces). Données de test fictives. */
class CompletudeTest {

    private val dossierComplet = Dossier(
        cin = "00000000",
        dateNaissance = LocalDate.of(2004, 3, 12),
        lieuNaissance = "Ville fictive",
        telephone = "00 000 000",
        adresse = "Adresse fictive",
        bacSection = "Section fictive",
        bacAnnee = 2022,
        bacMoyenne = 13.5,
        licence = "Licence fictive",
        parcours = "Parcours fictif",
        etablissementOrigine = "Établissement fictif",
        moyL1 = 12.0,
        moyL2 = 13.0,
        moyL3 = 14.0,
        mention = "AB",
        session = "PRINCIPALE",
        nbRedoublements = 0,
        anneeObtention = 2025
    )

    private fun piece(type: TypeDocument, statut: SyncStatus = SyncStatus.SYNCED) =
        Document(type, "fichier-fictif", 1000, statut, null, null, surLeTelephone = true)

    private val piecesObligatoires = TypeDocument.entries.filter { it.obligatoire }.map { piece(it) }

    @Test
    fun `dossier vide a 0 pour cent et tout manque`() {
        val completude = Completude.calculer(Dossier(), emptyList())
        assertEquals(0, completude.pourcentage)
        assertEquals(18, completude.champsManquants.size)
        assertEquals(7, completude.piecesManquantes.size)
        assertFalse(completude.estComplet)
    }

    @Test
    fun `tout rempli sans lettre de motivation donne 100 pour cent`() {
        val completude = Completude.calculer(dossierComplet, piecesObligatoires)
        assertEquals(100, completude.pourcentage)
        assertTrue(completude.estComplet)
    }

    @Test
    fun `un texte fait d'espaces compte comme vide et le pourcentage est arrondi vers le bas`() {
        val completude = Completude.calculer(dossierComplet.copy(adresse = "   "), piecesObligatoires)
        assertEquals(listOf(ChampDossier.ADRESSE), completude.champsManquants)
        // 24 éléments sur 25 → 96 %
        assertEquals(96, completude.pourcentage)
    }

    @Test
    fun `une piece refusee ne compte pas mais une piece en attente d'envoi compte`() {
        val pieces = piecesObligatoires.map {
            when (it.type) {
                TypeDocument.CV -> it.copy(syncStatus = SyncStatus.FAILED)
                TypeDocument.PHOTO -> it.copy(syncStatus = SyncStatus.PENDING)
                else -> it
            }
        }
        val completude = Completude.calculer(dossierComplet, pieces)
        assertEquals(listOf(TypeDocument.CV), completude.piecesManquantes)
    }
}
