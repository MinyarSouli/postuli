package com.postuli.backend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de POST /api/v1/auth/register.
 * Mot de passe limité à 72 caractères : BCrypt n'utilise pas les octets au-delà de 72.
 */
public record RegisterRequest(
		@NotBlank(message = "est obligatoire") String nom,
		@NotBlank(message = "est obligatoire") String prenom,
		@NotBlank(message = "est obligatoire") @Email(message = "n'est pas une adresse email valide") String email,
		@NotBlank(message = "est obligatoire")
		@Size(min = 8, max = 72, message = "doit contenir entre 8 et 72 caractères") String motDePasse) {
}
