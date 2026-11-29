package com.postuli.app.data.data_sources.remote

import com.postuli.app.common.Constants
import com.postuli.app.data.data_sources.remote.dto.AuthResponseDto
import com.postuli.app.data.data_sources.remote.dto.LoginRequestDto
import com.postuli.app.data.data_sources.remote.dto.OffreDetailDto
import com.postuli.app.data.data_sources.remote.dto.OffreDto
import com.postuli.app.data.data_sources.remote.dto.RegisterRequestDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Les routes de l'API Postuli (préfixe /api/v1 dans Constants.BASE_URL), comme CoinPaprikaApi dans Crypto. */
interface PostuliApi {
    @POST("auth/register")
    suspend fun register(@Body requete: RegisterRequestDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body requete: LoginRequestDto): AuthResponseDto

    /** Liste filtrée ; un paramètre null n'est pas envoyé (filtre ignoré par le serveur). */
    @GET("offres")
    suspend fun getOffres(
        @Query("domaine") domaine: String?,
        @Query("type") type: String?,
        @Query("ville") ville: String?,
        @Query("ouvertes") ouvertes: Boolean?
    ): List<OffreDto>

    @GET("offres/{${Constants.PARAM_OFFRE_ID}}")
    suspend fun getOffreById(@Path(Constants.PARAM_OFFRE_ID) offreId: Long): OffreDetailDto
}
