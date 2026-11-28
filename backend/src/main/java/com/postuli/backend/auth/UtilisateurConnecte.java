package com.postuli.backend.auth;

import com.postuli.backend.etudiant.Role;

/**
 * Qui fait la requête, d'après son jeton JWT. Spring Security le garde pendant toute la requête
 * (c'est le « principal ») ; les contrôleurs pourront le récupérer avec @AuthenticationPrincipal.
 */
public record UtilisateurConnecte(Long id, String email, Role role) {
}
