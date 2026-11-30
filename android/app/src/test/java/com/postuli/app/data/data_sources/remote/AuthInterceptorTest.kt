package com.postuli.app.data.data_sources.remote

import com.postuli.app.data.data_sources.local.TokenStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import io.mockk.slot
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

/**
 * La session ne doit disparaître QUE sur un vrai 401 du serveur : une coupure réseau (mode avion, PC éteint)
 * ou une panne du serveur (500) la gardent, pour que l'app reste utilisable hors ligne. Jeton FICTIF.
 */
class AuthInterceptorTest {

    private val tokenStore = mockk<TokenStore>()
    private val intercepteur = AuthInterceptor(tokenStore)
    private val chain = mockk<Interceptor.Chain>()
    private val envoyee = slot<Request>()

    init {
        coEvery { tokenStore.lireToken() } returns "jeton-fictif"
        coEvery { tokenStore.effacer() } just Runs
    }

    private fun appeler(url: String, code: Int?): Response {
        val requete = Request.Builder().url(url).build()
        every { chain.request() } returns requete
        if (code == null) {
            every { chain.proceed(capture(envoyee)) } throws IOException("réseau absent")
        } else {
            every { chain.proceed(capture(envoyee)) } answers {
                Response.Builder().request(envoyee.captured).protocol(Protocol.HTTP_1_1).code(code).message("").build()
            }
        }
        return intercepteur.intercept(chain)
    }

    @Test
    fun reponse401_effaceLaSession() {
        appeler("http://192.168.1.10:8080/api/v1/offres", 401)

        assertEquals("Bearer jeton-fictif", envoyee.captured.header("Authorization"))
        coVerify(exactly = 1) { tokenStore.effacer() }
    }

    @Test
    fun erreurServeur500_garderLaSession() {
        appeler("http://192.168.1.10:8080/api/v1/offres", 500)

        coVerify(exactly = 0) { tokenStore.effacer() }
    }

    @Test
    fun reseauAbsent_garderLaSession() {
        try {
            appeler("http://192.168.1.10:8080/api/v1/offres", null)
        } catch (e: IOException) {
            // Attendu : l'erreur remonte au use case, qui affiche « Hors ligne »
        }

        coVerify(exactly = 0) { tokenStore.effacer() }
    }

    @Test
    fun routeAuth_sansJetonNiEffacement() {
        appeler("http://192.168.1.10:8080/api/v1/auth/login", 401)

        assertNull(envoyee.captured.header("Authorization"))
        coVerify(exactly = 0) { tokenStore.effacer() }
    }
}
