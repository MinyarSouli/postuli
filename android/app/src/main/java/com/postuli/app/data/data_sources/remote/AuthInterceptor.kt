package com.postuli.app.data.data_sources.remote

import com.postuli.app.data.data_sources.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Ajoute l'en-tête « Authorization: Bearer <jeton> » à chaque requête quand une session existe.
 * Les routes /auth/ (connexion, inscription) n'en ont pas besoin : on ne l'ajoute pas.
 * Si le serveur refuse le jeton (401), la session est effacée.
 */
class AuthInterceptor(
    private val tokenStore: TokenStore
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val requete = chain.request()
        if (requete.url.encodedPath.contains("/auth/")) {
            return chain.proceed(requete)
        }
        // OkHttp exécute les requêtes sur un fil d'arrière-plan : attendre la lecture de DataStore ne bloque pas l'écran
        val token = runBlocking { tokenStore.lireToken() } ?: return chain.proceed(requete)
        val requeteAvecJeton = requete.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        val reponse = chain.proceed(requeteAvecJeton)
        // 401 alors qu'on a envoyé un jeton : il est expiré ou invalide. On efface la session ;
        // MainViewModel le voit et ramène l'étudiante à l'écran de connexion.
        if (reponse.code == 401) {
            runBlocking { tokenStore.effacer() }
        }
        return reponse
    }
}
