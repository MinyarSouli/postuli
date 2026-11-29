package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.domain.models.Etudiant

/** Bloc « etudiant » de la réponse d'authentification. */
data class EtudiantDto(
    val id: Long,
    val nom: String,
    val prenom: String,
    val email: String,
    val role: String
)

fun EtudiantDto.toEtudiant(): Etudiant {
    return Etudiant(id = id, nom = nom, prenom = prenom, email = email, role = role)
}
