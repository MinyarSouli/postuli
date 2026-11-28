package com.postuli.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Corps de POST /api/v1/auth/login. */
public record LoginRequest(
		@NotBlank(message = "est obligatoire") String email,
		@NotBlank(message = "est obligatoire") String motDePasse) {
}
