package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.DossierEntity
import com.postuli.app.data.data_sources.local.entities.OffreEntity
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.data.repositories.NotificationRepository
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.EstimationChances
import com.postuli.app.domain.models.Jugement
import com.postuli.app.domain.models.NouvelleOffre
import com.postuli.app.domain.models.ResultatEligibilite
import com.postuli.app.domain.models.ResultatScore
import com.postuli.app.domain.models.StatutEligibilite
import com.postuli.app.domain.models.SyncStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Vérification des nouvelles offres (correctif 03), avec des repositories et un juge simulés par MockK :
 * seules les offres ouvertes, conformes aux préférences et pas « Non éligible » sont notifiées.
 * Offres et dossier FICTIFS.
 */
class VerifierNouvellesOffresUseCaseTest {

    private val offres = mockk<OffreRepository>(relaxed = true)
    private val dossiers = mockk<DossierRepository>()
    private val notifications = mockk<NotificationRepository>(relaxed = true)
    private val juger = mockk<JugerOffreUseCase>()
    private val verifier = VerifierNouvellesOffresUseCase(offres, dossiers, notifications, juger)

    private val dossier = DossierEntity(
        etudiantId = 1, cin = null, dateNaissance = null, lieuNaissance = null, telephone = null, adresse = null,
        bacSection = null, bacAnnee = null, bacMoyenne = null, licence = "Licence de test", parcours = null,
        etablissementOrigine = null, moyL1 = 12.0, moyL2 = 13.0, moyL3 = 14.0, mention = null, session = null,
        nbRedoublements = 0, anneeObtention = null, domainesJson = "[\"informatique\"]", typesSouhaitesJson = "[]",
        villesJson = "[]", version = 1, syncStatus = SyncStatus.SYNCED, messageErreur = null, localUpdatedAt = 0,
        lastFetchedAt = 0
    )

    private fun offre(id: Long, domaine: String = "informatique") = OffreEntity(
        id = id, titre = "Offre $id (fictive)", type = "MASTERE_PRO", domaine = domaine, etablissementId = 1,
        etablissementNom = "ISET Démo B (fictif)", etablissementVille = "Tunis", etablissementSiteWeb = null, nbPlaces = null,
        dateOuverture = null, dateLimite = null, statut = "OUVERTE", lienOfficiel = null, conditionsJson = null,
        piecesJson = null, formuleJson = null, seuilAnneePrecedente = null, lastFetchedAt = 0, detailFetchedAt = 1
    )

    private fun jugement(statut: StatutEligibilite) = Jugement(
        ResultatEligibilite(statut, emptyList(), emptyList()),
        ResultatScore.Indisponible("test"),
        EstimationChances.Indisponible("test")
    )

    private fun resultat() = runBlocking { verifier().toList().last() }

    private fun avecDossier() {
        every { dossiers.getDossier() } returns flowOf(dossier)
        every { dossiers.getDocuments() } returns flowOf(emptyList())
    }

    @Test
    fun `seules les offres conformes et pas non eligibles sont notifiees`() {
        avecDossier()
        coEvery { offres.prendreOffresNonSignalees() } returns listOf(offre(1), offre(2), offre(3), offre(4, domaine = "droit"))
        every { juger(match { it.id == 1L }, any(), any()) } returns jugement(StatutEligibilite.ELIGIBLE)
        every { juger(match { it.id == 2L }, any(), any()) } returns jugement(StatutEligibilite.NON_ELIGIBLE)
        every { juger(match { it.id == 3L }, any(), any()) } returns jugement(StatutEligibilite.PIECES_MANQUANTES)
        every { juger(match { it.id == 4L }, any(), any()) } returns jugement(StatutEligibilite.ELIGIBLE)
        val notifiees = slot<List<NouvelleOffre>>()
        every { notifications.notifierNouvellesOffres(capture(notifiees)) } returns Unit

        val fin = resultat()

        assertEquals(2, (fin as Resource.Success).data)
        assertEquals(listOf(1L to StatutEligibilite.ELIGIBLE, 3L to StatutEligibilite.PIECES_MANQUANTES),
            notifiees.captured.map { it.offre.id to it.eligibilite })
    }

    @Test
    fun `serveur injoignable - erreur, rien n'est marque comme vu ni notifie`() {
        avecDossier()
        coEvery { offres.verifierNouvellesOffres() } throws IOException("hors ligne")

        val fin = resultat()

        assertTrue(fin is Resource.Error)
        coVerify(exactly = 0) { offres.prendreOffresNonSignalees() }
        verify(exactly = 0) { notifications.notifierNouvellesOffres(any()) }
    }

    @Test
    fun `dossier pas encore telecharge - les offres restent a signaler plus tard`() {
        every { dossiers.getDossier() } returns flowOf(null)

        val fin = resultat()

        assertEquals(0, (fin as Resource.Success).data)
        coVerify(exactly = 0) { offres.prendreOffresNonSignalees() }
    }
}
