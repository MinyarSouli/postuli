package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.CandidatureEntity
import com.postuli.app.data.repositories.CandidatureRepository
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.FichierChoisi
import com.postuli.app.domain.models.FormatFichier
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.TypeDocument
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Use cases qui écrivent sur le téléphone, avec des repositories simulés par MockK : rien n'est écrit si une règle
 * (celle du serveur) n'est pas respectée. Données FICTIVES.
 */
class DossierUseCasesTest {

    private val dossiers = mockk<DossierRepository>(relaxed = true)
    private val candidatures = mockk<CandidatureRepository>(relaxed = true)

    private fun <T> dernier(flow: Flow<Resource<T>>): Resource<T> = runBlocking { flow.toList().last() }

    // --- SaveDossierUseCase ---

    @Test
    fun `enregistrer - dossier invalide refuse sans rien ecrire`() {
        val fin = dernier(SaveDossierUseCase(dossiers)(Dossier(cin = "1234567", moyL3 = 21.0)))

        assertTrue(fin is Resource.Error)
        assertTrue(fin.message!!.contains("CIN") && fin.message!!.contains("Moyenne L3"))
        coVerify(exactly = 0) { dossiers.enregistrerDossier(any()) }
    }

    @Test
    fun `enregistrer - dossier valide ecrit, dossier jamais telecharge refuse`() {
        val dossier = Dossier(cin = "00000000", moyL3 = 14.0)
        assertTrue(dernier(SaveDossierUseCase(dossiers)(dossier)) is Resource.Success)
        coVerify(exactly = 1) { dossiers.enregistrerDossier(dossier) }

        coEvery { dossiers.enregistrerDossier(any()) } throws IllegalStateException("pas téléchargé")
        assertTrue(dernier(SaveDossierUseCase(dossiers)(dossier)) is Resource.Error)
    }

    // --- AjouterDocumentUseCase ---

    private fun ajouter(type: TypeDocument, fichier: FichierChoisi): Resource<Unit> {
        coEvery { dossiers.lireFichier("content://fichier") } returns fichier
        return dernier(AjouterDocumentUseCase(dossiers)(type, "content://fichier"))
    }

    @Test
    fun `piece - taille, fichier vide et format refuses avant la copie`() {
        assertEquals("Le fichier dépasse 5 Mo.", ajouter(TypeDocument.CV, FichierChoisi("cv.pdf", 6L * 1024 * 1024, FormatFichier.PDF)).message)
        assertEquals("Le fichier est vide.", ajouter(TypeDocument.CV, FichierChoisi("cv.pdf", 0, FormatFichier.PDF)).message)
        assertTrue(ajouter(TypeDocument.PHOTO, FichierChoisi("photo.pdf", 1000, FormatFichier.PDF)).message!!.contains("JPEG ou PNG"))
        assertTrue(ajouter(TypeDocument.RELEVE_L3, FichierChoisi("releve.txt", 1000, null)) is Resource.Error)
        coVerify(exactly = 0) { dossiers.ajouterDocument(any(), any(), any()) }
    }

    @Test
    fun `piece - CIN en image acceptee et copiee`() {
        val photoCin = FichierChoisi("cin.jpg", 200_000, FormatFichier.JPEG)
        assertTrue(ajouter(TypeDocument.CIN, photoCin) is Resource.Success)
        coVerify(exactly = 1) { dossiers.ajouterDocument(TypeDocument.CIN, "content://fichier", photoCin) }
    }

    // --- ChangerStatutCandidatureUseCase ---

    private fun candidature(statut: StatutCandidature) = CandidatureEntity(
        offreId = 7, etudiantId = 1, serveurId = 70, offreTitre = "Offre (fictive)", etablissement = "Établissement fictif",
        dateLimite = null, statut = statut.name, statutDemande = null, scoreCalcule = null, dateEnvoi = null,
        syncStatus = SyncStatus.SYNCED, messageErreur = null, lastFetchedAt = 0
    )

    @Test
    fun `statut - transition de la section 10 permise, transition interdite refusee`() {
        coEvery { candidatures.trouverCandidature(7) } returns candidature(StatutCandidature.A_ENVOYER)
        val changer = ChangerStatutCandidatureUseCase(candidatures)

        assertTrue(dernier(changer(7, StatutCandidature.ENVOYEE_DECLAREE)) is Resource.Success)
        assertTrue(dernier(changer(7, StatutCandidature.ACCEPTEE)) is Resource.Error)
        assertTrue(dernier(changer(7, StatutCandidature.ENVOYEE_CONFIRMEE)) is Resource.Error)
        coVerify(exactly = 1) { candidatures.changerStatut(7, any()) }
    }
}
