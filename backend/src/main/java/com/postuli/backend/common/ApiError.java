package com.postuli.backend.common;

import java.time.Instant;

/**
 * Format commun de toutes les réponses d'erreur de l'API.
 * Exemple : {"status":400,"code":"VALIDATION_ERROR","message":"...","timestamp":"2026-07-15T10:30:00Z"}
 */
public record ApiError(int status, String code, String message, Instant timestamp) {

	public static ApiError of(int status, String code, String message) {
		return new ApiError(status, code, message, Instant.now());
	}
}
