package com.postuli.app.data.data_sources.remote

import com.postuli.app.data.data_sources.local.AdresseServeurStore
import com.postuli.app.domain.models.AdresseServeur
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Adresse du serveur choisie à chaque requête (correctif 04, debug seulement) : Retrofit est créé une fois avec
 * Constants.BASE_URL, et cet intercepteur remplace l'hôte et le port par l'adresse actuelle. Changer d'adresse
 * ne demande donc pas de redémarrer l'app.
 * Si le serveur ne répond pas (connexion refusée, délai dépassé...), il lance la recherche du serveur et rejoue la
 * requête UNE fois à la nouvelle adresse. Sinon l'erreur d'origine remonte (écran « Hors ligne », file d'attente).
 */
class HoteInterceptor(
    private val store: AdresseServeurStore,
    private val actif: Boolean,
    /** Recherche du serveur (ServeurRepository.rechercher) ; null si rien ne répond. */
    private val rechercher: suspend () -> AdresseServeur?
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        if (!actif) return chain.proceed(chain.request())
        // OkHttp exécute les requêtes sur un fil d'arrière-plan : attendre DataStore ne bloque pas l'écran
        val adresse = runBlocking { store.lire() }
        try {
            return chain.proceed(chain.request().vers(adresse))
        } catch (e: IOException) {
            if (!serveurInjoignable(e) || chain.call().isCanceled()) throw e
            val nouvelle = runBlocking { rechercher() }
            if (nouvelle == null || nouvelle == adresse) throw e
            return chain.proceed(chain.request().vers(nouvelle))
        }
    }

    companion object {
        /** Erreurs qui veulent dire « personne ne répond à cette adresse » (et pas une réponse coupée, par exemple). */
        fun serveurInjoignable(e: IOException): Boolean =
            e is ConnectException || e is SocketTimeoutException || e is NoRouteToHostException || e is UnknownHostException

        private fun Request.vers(adresse: AdresseServeur): Request =
            newBuilder().url(url.newBuilder().host(adresse.hote).port(adresse.port).build()).build()
    }
}
