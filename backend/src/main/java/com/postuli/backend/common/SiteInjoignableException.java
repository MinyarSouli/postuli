package com.postuli.backend.common;

/** Le site surveillé n'a pas répondu (ou a renvoyé une erreur) : réponse 502 SITE_INJOIGNABLE. */
public class SiteInjoignableException extends RuntimeException {

	public SiteInjoignableException(String message, Throwable cause) {
		super(message, cause);
	}
}
