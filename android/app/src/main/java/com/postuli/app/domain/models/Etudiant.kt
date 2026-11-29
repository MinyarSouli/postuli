package com.postuli.app.domain.models

/** L'étudiante connectée, telle que l'app l'affiche (écran Profil). */
data class Etudiant(
    val id: Long,
    val nom: String,
    val prenom: String,
    val email: String,
    val role: String
)
