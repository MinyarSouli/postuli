package com.postuli.backend.auth.dto;

import com.postuli.backend.etudiant.Role;

/** Informations du compte renvoyées après connexion (pour l'écran Profil de l'app). Jamais le mot de passe. */
public record EtudiantDto(Long id, String nom, String prenom, String email, Role role) {
}
