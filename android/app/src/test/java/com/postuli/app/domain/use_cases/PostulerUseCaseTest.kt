package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.data.data_sources.local.entities.OffreEntity
import com.postuli.app.data.repositories.CandidatureRepository
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.DemandeCandidature
import com.postuli.app.domain.models.StatutEligibilite
import com.postuli.app.domain.models.SyncStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * PostulerUseCase avec des repositories simulés par MockK : règles vérifiées AVANT d'écrire sur le téléphone
 * (offre ouverte, pas de doublon). Offres et candidatures FICTIVES.
 */
class PostulerUseCaseTest {

    private val candidatures = mockk<CandidatureRepository>(relaxed = true)
    private val offres = mockk<OffreRepository>()
    private val postuler = PostulerUseCase(candidatures, offres)

    private fun offre(id: Long, statut: String, dateLimite: LocalDate? = LocalDate.now().plusDays(10)) = OffreEntity(
        id = id, titre = "Offre $id (fictive)", type = "MASTERE_PRO", domaine = "informatique", etablissementId = 1,
        etablissementNom = "Établissement fictif", etablissementVille = "Nabeul", etablissementSiteWeb = null, nbPlaces = null,
        dateOuverture = null, dateLimite = dateLimite?.toString(), statut = statut, lienOfficiel = null, conditionsJson = null,
        piecesJson = null, formuleJson = null, seuilAnneePrecedente = null, lastFetchedAt = 0, detailFetchedAt = null
    )

    private fun candidature(offreId: Long, syncStatus: SyncStatus, serveurId: Long?) = CandidatureEntity(
        offreId = offreId, etudiantId = 1, serveurId = serveurId, offreTitre = "Offre (fictive)", etablissement = "Établissement fictif",
        dateLimite = null, statut = "A_ENVOYER", statutDemande = null, scoreCalcule = null, dateEnvoi = null,
        syncStatus = syncStatus, messageErreur = null, lastFetchedAt = 0
    )

    private fun resultat(vararg demandes: DemandeCandidature) = runBlocking { postuler(demandes.toList()).toList().last() }

    @Test
    fun `juge non eligible - refusee, rien n'est ecrit`() {
        every { offres.getOffre(6) } returns flowOf(offre(6, "OUVERTE"))
        coEvery { candidatures.trouverCandidature(6) } returns null

        val fin = resultat(DemandeCandidature(6, null, StatutEligibilite.NON_ELIGIBLE))

        assertTrue(fin is Resource.Error)
        assertTrue(fin.message!!.contains("conditions"))
        coVerify(exactly = 0) { candidatures.postuler(any()) }
    }

    @Test
    fun `offre ouverte et sans candidature - creee avec le score du juge`() {
        every { offres.getOffre(1) } returns flowOf(offre(1, "OUVERTE"))
        coEvery { candidatures.trouverCandidature(1) } returns null
        coEvery { candidatures.postuler(any()) } returns 1

        val fin = resultat(DemandeCandidature(1, 13.25))

        assertTrue(fin is Resource.Success)
        assertEquals(1, fin.data)
        coVerify(exactly = 1) { candidatures.postuler(listOf(DemandeCandidature(1, 13.25))) }
    }

    @Test
    fun `offre fermee ou date limite depassee - refus sans rien ecrire`() {
        every { offres.getOffre(2) } returns flowOf(offre(2, "FERMEE"))
        every { offres.getOffre(3) } returns flowOf(offre(3, "OUVERTE", LocalDate.now().minusDays(1)))
        coEvery { candidatures.trouverCandidature(any()) } returns null

        val fin = resultat(DemandeCandidature(2, null), DemandeCandidature(3, null))

        assertTrue(fin is Resource.Error)
        assertTrue(fin.message!!.contains("n'accepte pas de candidature"))
        coVerify(exactly = 0) { candidatures.postuler(any()) }
    }

    @Test
    fun `deja postule - refus, candidature refusee a sa creation - nouvel essai permis`() {
        every { offres.getOffre(any()) } answers { flowOf(offre(firstArg(), "OUVERTE")) }
        coEvery { candidatures.trouverCandidature(4) } returns candidature(4, SyncStatus.SYNCED, serveurId = 40)
        coEvery { candidatures.trouverCandidature(5) } returns candidature(5, SyncStatus.FAILED, serveurId = null)
        coEvery { candidatures.postuler(any()) } returns 1

        val fin = resultat(DemandeCandidature(4, null), DemandeCandidature(5, null))

        assertTrue(fin is Resource.Success)
        coVerify { candidatures.postuler(listOf(DemandeCandidature(5, null))) }
    }

    @Test
    fun `liste vide - refus`() {
        assertTrue(resultat() is Resource.Error)
    }
}
