package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.data.repositories.CandidatureRepository
import com.postuli.app.data.repositories.NotificationRepository
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.SyncStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * « J'ai envoyé ma candidature » (correctif 07) : le numéro lu sur la confirmation du site part avec le statut ;
 * et l'état des notifications lu pour le Profil. Repositories simulés par MockK, données FICTIVES.
 */
class ChangerStatutCandidatureUseCaseTest {

    private val candidatures = mockk<CandidatureRepository>(relaxed = true)
    private val changerStatut = ChangerStatutCandidatureUseCase(candidatures)

    private fun aEnvoyer() = CandidatureEntity(
        offreId = 3, etudiantId = 1, serveurId = 30, offreTitre = "Offre (fictive)", etablissement = "ISET Démo A (fictif)",
        dateLimite = null, statut = "A_ENVOYER", statutDemande = null, scoreCalcule = null, dateEnvoi = null,
        syncStatus = SyncStatus.SYNCED, messageErreur = null, lastFetchedAt = 0
    )

    @Test
    fun `envoi declare - le numero de dossier lu est transmis`() = runBlocking {
        coEvery { candidatures.trouverCandidature(3) } returns aEnvoyer()

        val fin = changerStatut(3, StatutCandidature.ENVOYEE_DECLAREE, "ISETA-7KQ2ZD").toList().last()

        assertTrue(fin is Resource.Success)
        coVerify { candidatures.changerStatut(3, StatutCandidature.ENVOYEE_DECLAREE, "ISETA-7KQ2ZD") }
    }

    @Test
    fun `sans numero lu - statut seul, comme avant`() = runBlocking {
        coEvery { candidatures.trouverCandidature(3) } returns aEnvoyer()

        changerStatut(3, StatutCandidature.ENVOYEE_DECLAREE).toList()

        coVerify { candidatures.changerStatut(3, StatutCandidature.ENVOYEE_DECLAREE, null) }
    }

    @Test
    fun `notifications - etat du telephone lu par le use case`() {
        val notifications = mockk<NotificationRepository>()
        every { notifications.notificationsAutorisees() } returnsMany listOf(false, true)
        val autorisees = NotificationsAutoriseesUseCase(notifications)

        assertEquals(false, autorisees())
        assertEquals(true, autorisees())
    }
}
