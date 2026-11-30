package com.postuli.app.data.data_sources.remote

import com.postuli.app.data.data_sources.local.AdresseServeurStore
import com.postuli.app.domain.models.AdresseServeur
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import java.net.ConnectException

/**
 * Adresse choisie à chaque requête (correctif 04) : réécriture de l'hôte, et requête rejouée une seule fois à la
 * nouvelle adresse quand le serveur ne répond pas. Chaîne OkHttp simulée par MockK.
 */
class HoteInterceptorTest {

    private val ancienne = AdresseServeur("192.168.1.37")
    private val pc = AdresseServeur("192.168.1.111")
    private val store = mockk<AdresseServeurStore>()
    private val chain = mockk<Interceptor.Chain>()
    private val requete = Request.Builder().url("http://192.168.1.37:8080/api/v1/offres?ouvertes=true").build()
    private var recherches = 0

    init {
        coEvery { store.lire() } returns ancienne
        every { chain.request() } returns requete
        every { chain.call() } returns mockk<Call> { every { isCanceled() } returns false }
    }

    private fun intercepteur(trouvee: AdresseServeur?, actif: Boolean = true) =
        HoteInterceptor(store, actif) { recherches++; trouvee }

    private fun reponse(requete: Request) =
        Response.Builder().request(requete).protocol(Protocol.HTTP_1_1).code(200).message("OK").build()

    @Test
    fun `l'adresse enregistree remplace celle de Retrofit, chemin et parametres gardes`() {
        coEvery { store.lire() } returns pc
        every { chain.proceed(any()) } answers { reponse(firstArg()) }

        val resultat = intercepteur(trouvee = null).intercept(chain)

        assertEquals("http://192.168.1.111:8080/api/v1/offres?ouvertes=true", resultat.request.url.toString())
        assertEquals(0, recherches)
    }

    @Test
    fun `serveur injoignable - recherche puis requete rejouee a la nouvelle adresse`() {
        every { chain.proceed(match { it.url.host == "192.168.1.37" }) } throws ConnectException("refusée")
        every { chain.proceed(match { it.url.host == "192.168.1.111" }) } answers { reponse(firstArg()) }

        val resultat = intercepteur(trouvee = pc).intercept(chain)

        assertEquals("192.168.1.111", resultat.request.url.host)
        assertEquals(1, recherches)
    }

    @Test
    fun `serveur introuvable - l'erreur d'origine remonte, pas de rejeu`() {
        val erreur = ConnectException("refusée")
        every { chain.proceed(any()) } throws erreur

        val levee = assertThrows(ConnectException::class.java) { intercepteur(trouvee = null).intercept(chain) }

        assertSame(erreur, levee)
        verify(exactly = 1) { chain.proceed(any()) }
    }

    @Test
    fun `autre erreur reseau - pas de recherche`() {
        every { chain.proceed(any()) } throws IOException("réponse coupée")

        assertThrows(IOException::class.java) { intercepteur(trouvee = pc).intercept(chain) }

        assertEquals(0, recherches)
    }

    @Test
    fun `release - requete inchangee`() {
        every { chain.proceed(requete) } answers { reponse(firstArg()) }

        val resultat = intercepteur(trouvee = pc, actif = false).intercept(chain)

        assertSame(requete, resultat.request)
    }
}
