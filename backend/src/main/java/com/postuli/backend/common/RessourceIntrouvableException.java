package com.postuli.backend.common;

/** Levée quand une ressource demandée n'existe pas (ou n'est pas visible) ; devient une erreur 404 INTROUVABLE. */
public class RessourceIntrouvableException extends RuntimeException {

	public RessourceIntrouvableException(String message) {
		super(message);
	}
}
