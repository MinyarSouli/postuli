package com.postuli.app.data.data_sources.remote.dto

/** Corps de POST /auth/register. */
data class RegisterRequestDto(
    val nom: String,
    val prenom: String,
    val email: String,
    val motDePasse: String
)
