package com.postuli.backend.common;

/** Levée quand une création entre en conflit avec l'existant (email déjà utilisé...) ; devient 409 CONFLIT. */
public class ConflitException extends RuntimeException {

	public ConflitException(String message) {
		super(message);
	}
}
