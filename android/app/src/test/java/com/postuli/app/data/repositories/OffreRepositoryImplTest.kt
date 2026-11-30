package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.local.dao.OffreDao
import com.postuli.app.data.data_sources.local.entities.OffreEntity
import com.postuli.app.data.data_sources.remote.PostuliApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Test

/**
 * Cache récent (moins de 6 h) : l'écran ne rappelle pas le serveur, mais la vérification des nouvelles offres
 * (notifications sans FCM) relit toujours la liste, sans retélécharger les détails récents. Offre FICTIVE.
 */
class OffreRepositoryImplTest {

    private val maintenant = System.currentTimeMillis()
    private val api = mockk<PostuliApi>()
    private val dao = mockk<OffreDao>(relaxed = true)
    private val repository = OffreRepositoryImpl(api, dao, mockk(relaxed = true))

    private val offreRecente = OffreEntity(
        id = 1, titre = "Offre 1 (fictive)", type = "MASTERE_PRO", domaine = "informatique", etablissementId = 1,
        etablissementNom = "Établissement fictif", etablissementVille = "Nabeul", etablissementSiteWeb = null, nbPlaces = null,
        dateOuverture = null, dateLimite = null, statut = "OUVERTE", lienOfficiel = null, conditionsJson = null,
        piecesJson = null, formuleJson = null, seuilAnneePrecedente = null, lastFetchedAt = maintenant,
        detailFetchedAt = maintenant
    )

    init {
        every { dao.getDerniereMiseAJour() } returns flowOf(maintenant)
        coEvery { dao.trouverOffres() } returns listOf(offreRecente)
        coEvery { api.getOffres(any(), any(), any(), any()) } returns emptyList()
    }

    @Test
    fun rafraichirOffres_cacheRecent_aucunAppelReseau() = runBlocking {
        repository.rafraichirOffres(forcer = false)

        coVerify(exactly = 0) { api.getOffres(any(), any(), any(), any()) }
    }

    @Test
    fun rafraichirOffres_listeRecenteMaisDetailManquant_completeSeulementLeDetail() = runBlocking {
        // Coupure pendant le dernier téléchargement : le juge a besoin du détail pour marcher hors ligne
        coEvery { dao.trouverOffres() } returns listOf(offreRecente.copy(detailFetchedAt = null))
        coEvery { api.getOffreById(1) } throws java.io.IOException("hors ligne")

        repository.rafraichirOffres(forcer = false)

        coVerify(exactly = 0) { api.getOffres(any(), any(), any(), any()) }
        coVerify(exactly = 1) { api.getOffreById(1) }
    }

    @Test
    fun verifierNouvellesOffres_cacheRecent_listeRelueMaisPasLesDetailsRecents() = runBlocking {
        repository.verifierNouvellesOffres()

        coVerify(exactly = 1) { api.getOffres(null, null, null, null) }
        coVerify(exactly = 1) { dao.remplacerListe(any()) }
        coVerify(exactly = 0) { api.getOffreById(any()) }
    }
}
