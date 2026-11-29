package com.postuli.app.data.data_sources.remote.dto

/** Réponse de /auth/login et /auth/register : le jeton JWT et l'étudiante connectée. */
data class AuthResponseDto(
    val token: String,
    val etudiant: EtudiantDto
)
