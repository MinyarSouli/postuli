package com.postuli.backend.auth.dto;

/** Réponse de /auth/register et /auth/login : le jeton à envoyer ensuite, et le compte connecté. */
public record AuthResponse(String token, EtudiantDto etudiant) {
}
