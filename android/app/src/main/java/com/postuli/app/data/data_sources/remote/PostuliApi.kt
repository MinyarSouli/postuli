package com.postuli.app.data.data_sources.remote

import com.postuli.app.data.data_sources.remote.dto.AuthResponseDto
import com.postuli.app.data.data_sources.remote.dto.LoginRequestDto
import com.postuli.app.data.data_sources.remote.dto.RegisterRequestDto
import retrofit2.http.Body
import retrofit2.http.POST

/** Les routes de l'API Postuli (préfixe /api/v1 dans Constants.BASE_URL), comme CoinPaprikaApi dans Crypto. */
interface PostuliApi {
    @POST("auth/register")
    suspend fun register(@Body requete: RegisterRequestDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body requete: LoginRequestDto): AuthResponseDto
}
