package com.postuli.app.data.sync

import androidx.room.withTransaction
import com.postuli.app.data.data_sources.local.DataStoreEnMemoire
import com.postuli.app.data.data_sources.local.PostuliLocalDB
import com.postuli.app.data.data_sources.local.RappelsStore
import com.postuli.app.data.data_sources.local.dao.CandidatureDao
import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.data.data_sources.local.entities.PendingOperationEntity
import com.postuli.app.data.data_sources.notification.NotificationsLocales
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.data_sources.remote.dto.CandidatureDto
import com.postuli.app.data.data_sources.remote.dto.OffreCandidatureDto
import com.postuli.app.data.data_sources.remote.dto.StatutRequestDto
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.SyncStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Décision de l'établissement lue à la relecture des candidatures (correctif 06) : Room mis à jour, puis UNE
 * notification, même si la même décision est relue plusieurs fois. DAO, base et notifications simulés par MockK ;
 * vraie mémoire des notifications (RappelsStore sur un DataStore en mémoire). Données FICTIVES.
 */
class SynchronisationCandidaturesTest {

    private val dao = mockk<CandidatureDao>(relaxed = true)
    private val db = mockk<PostuliLocalDB>()
    private val notifications = mockk<NotificationsLocales>(relaxed = true)
    private val api = mockk<PostuliApi>()
    private val synchronisation = SynchronisationCandidatures(
        api, db, dao, notifications, RappelsStore(DataStoreEnMemoire())
    )

    init {
        // withTransaction est une fonction d'extension de Room : on exécute simplement le bloc
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction(any<suspend () -> Any?>()) } coAnswers { secondArg<suspend () -> Any?>().invoke() }
    }

    @After
    fun nettoyer() = unmockkStatic("androidx.room.RoomDatabaseKt")

    private fun locale(statut: StatutCandidature) = CandidatureEntity(
        offreId = 7, etudiantId = 1, serveurId = 70, offreTitre = "Mastère de test (fictif)",
        etablissement = "ISET Démo B (fictif)", dateLimite = null, statut = statut.name, statutDemande = null,
        scoreCalcule = null, dateEnvoi = null, syncStatus = SyncStatus.SYNCED, messageErreur = null, lastFetchedAt = 0,
        numeroDossier = "ISETB-AAAAAA"
    )

    private fun serveur(statut: StatutCandidature) = CandidatureDto(
        id = 70, offre = OffreCandidatureDto(7, "Mastère de test (fictif)", "ISET Démo B (fictif)", null),
        statut = statut.name, scoreCalcule = null, dateEnvoi = "2026-12-01T10:00:00Z", updatedAt = null,
        numeroDossier = "ISETB-AAAAAA", dateDecision = "2026-12-02T09:15:00Z"
    )

    @Test
    fun `acceptee - Room mis a jour puis une seule notification, meme relue deux fois`() = runBlocking {
        coEvery { dao.trouverCandidatures() } returns listOf(locale(StatutCandidature.ENVOYEE_CONFIRMEE))
        val ecrite = slot<CandidatureEntity>()
        coEvery { dao.upsert(capture(ecrite)) } returns Unit

        synchronisation.appliquerListeServeur(1, listOf(serveur(StatutCandidature.ACCEPTEE)), maintenant = 1)
        // Deuxième lecture qui croise la première (le cache n'a pas encore le nouveau statut) : pas de doublon
        synchronisation.appliquerListeServeur(1, listOf(serveur(StatutCandidature.ACCEPTEE)), maintenant = 2)

        assertEquals("ACCEPTEE", ecrite.captured.statut)
        assertEquals("2026-12-02T09:15:00Z", ecrite.captured.dateDecision)
        verify(exactly = 1) { notifications.decision(match { it.statut == StatutCandidature.ACCEPTEE && it.offreId == 7L }) }
    }

    @Test
    fun `liste d'attente puis acceptee - deux decisions differentes, deux notifications`() = runBlocking {
        coEvery { dao.trouverCandidatures() } returns listOf(locale(StatutCandidature.ENVOYEE_CONFIRMEE))
        synchronisation.appliquerListeServeur(1, listOf(serveur(StatutCandidature.LISTE_ATTENTE)), maintenant = 1)

        coEvery { dao.trouverCandidatures() } returns listOf(locale(StatutCandidature.LISTE_ATTENTE))
        synchronisation.appliquerListeServeur(1, listOf(serveur(StatutCandidature.ACCEPTEE)), maintenant = 2)

        verify(exactly = 2) { notifications.decision(any()) }
    }

    @Test
    fun `j'ai envoye en file d'attente - le numero de dossier part avec le statut`() = runBlocking {
        val operation = PendingOperationEntity(
            id = 5, etudiantId = 1, type = PendingOperationEntity.CHANGER_STATUT, offreId = 7,
            payload = """{"offreId":7,"statut":"ENVOYEE_DECLAREE","numeroDossier":"ISETB-AAAAAA"}""", createdAt = 0
        )
        coEvery { dao.trouverOperations() } returns listOf(operation)
        coEvery { dao.trouverCandidature(7) } returns locale(StatutCandidature.A_ENVOYER).copy(numeroDossier = null)
        val envoye = slot<StatutRequestDto>()
        coEvery { api.changerStatut(70, capture(envoye)) } returns serveur(StatutCandidature.ENVOYEE_DECLAREE)

        synchronisation.envoyerOperationsEnAttente()

        assertEquals(StatutRequestDto("ENVOYEE_DECLAREE", "ISETB-AAAAAA"), envoye.captured)
        coVerify { dao.supprimerOperation(5) }
    }

    @Test
    fun `statut inchange - aucune notification`() = runBlocking {
        coEvery { dao.trouverCandidatures() } returns listOf(locale(StatutCandidature.EN_ETUDE))

        synchronisation.appliquerListeServeur(1, listOf(serveur(StatutCandidature.EN_ETUDE)), maintenant = 1)

        verify(exactly = 0) { notifications.decision(any()) }
        coVerify(exactly = 1) { dao.upsert(any()) }
    }
}
