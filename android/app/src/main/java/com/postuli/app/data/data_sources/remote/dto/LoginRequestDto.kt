package com.postuli.app.data.data_sources.remote.dto

/** Corps de POST /auth/login. */
data class LoginRequestDto(
    val email: String,
    val motDePasse: String
)
