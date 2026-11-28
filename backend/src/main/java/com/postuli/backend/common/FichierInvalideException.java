package com.postuli.backend.common;

/** Levée quand un fichier téléversé est refusé (format non autorisé, vide, plus de 5 Mo) ; devient 400 FICHIER_INVALIDE. */
public class FichierInvalideException extends RuntimeException {

	public FichierInvalideException(String message) {
		super(message);
	}
}
