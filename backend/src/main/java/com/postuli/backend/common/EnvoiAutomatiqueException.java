package com.postuli.backend.common;

/** L'envoi automatique sur le faux site a échoué (page injoignable, champ absent, pas de confirmation) : 502. */
public class EnvoiAutomatiqueException extends RuntimeException {

	public EnvoiAutomatiqueException(String message, Throwable cause) {
		super(message, cause);
	}
}
