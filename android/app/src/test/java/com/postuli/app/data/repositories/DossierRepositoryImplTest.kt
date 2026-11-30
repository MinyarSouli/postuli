package com.postuli.app.data.repositories

import androidx.work.WorkManager
import com.postuli.app.data.data_sources.local.PostuliLocalDB
import com.postuli.app.data.data_sources.local.StockageDocuments
import com.postuli.app.data.data_sources.local.TokenStore
import com.postuli.app.data.data_sources.local.dao.DocumentDao
import com.postuli.app.data.data_sources.local.dao.DossierDao
import com.postuli.app.data.data_sources.local.entities.DossierEntity
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.domain.models.Etudiant
import com.postuli.app.domain.models.SyncStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

/**
 * Préchargement du dossier (correctif hors ligne) : VerificationWorker appelle rafraichirDossier(forcer = false)
 * à la connexion et à chaque démarrage. Le serveur n'est appelé que si le dossier est absent ou a plus de 6 h.
 * Étudiante FICTIVE.
 */
class DossierRepositoryImplTest {

    private val maintenant = System.currentTimeMillis()
    private val api = mockk<PostuliApi>()
    private val dossierDao = mockk<DossierDao>()
    private val documentDao = mockk<DocumentDao>()
    private val tokenStore = mockk<TokenStore>()
    private val repository = DossierRepositoryImpl(
        api, mockk<PostuliLocalDB>(), dossierDao, documentDao, mockk<StockageDocuments>(), tokenStore, mockk<WorkManager>()
    )

    init {
        every { tokenStore.etudiant } returns flowOf(Etudiant(1, "Fictive", "Étudiante", "fictive@exemple.tn", "ETUDIANT"))
        coEvery { documentDao.trouverAEnvoyer() } returns emptyList()
        coEvery { documentDao.trouverASupprimer() } returns emptyList()
        // La relecture s'arrête à l'appel réseau : on vérifie seulement s'il a lieu
        coEvery { api.getDossier() } throws IOException("hors ligne")
    }

    private fun dossierLuIlYA(ms: Long): DossierEntity = mockk {
        every { syncStatus } returns SyncStatus.SYNCED
        every { lastFetchedAt } returns maintenant - ms
    }

    @Test
    fun dossierRecent_aucunAppelReseau() = runBlocking {
        coEvery { dossierDao.trouverDossier() } returns dossierLuIlYA(60_000)

        repository.rafraichirDossier(forcer = false)

        coVerify(exactly = 0) { api.getDossier() }
    }

    @Test
    fun dossierAbsent_telechargeDesLaConnexion() {
        coEvery { dossierDao.trouverDossier() } returns null

        assertThrows(IOException::class.java) { runBlocking { repository.rafraichirDossier(forcer = false) } }
        coVerify(exactly = 1) { api.getDossier() }
    }

    @Test
    fun dossierDePlusDe6h_estRelu() {
        coEvery { dossierDao.trouverDossier() } returns dossierLuIlYA(7 * 60 * 60 * 1000L)

        assertThrows(IOException::class.java) { runBlocking { repository.rafraichirDossier(forcer = false) } }
        coVerify(exactly = 1) { api.getDossier() }
    }
}
