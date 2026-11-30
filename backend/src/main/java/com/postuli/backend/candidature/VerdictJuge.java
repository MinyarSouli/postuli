package com.postuli.backend.candidature;

/**
 * Verdict du juge de l'app au moment de postuler (section 10 : le juge vit dans l'app, le serveur ne le recalcule
 * pas). Il sert à une seule chose : l'envoi automatique au faux site n'a lieu que pour ELIGIBLE (correctif 03).
 */
public enum VerdictJuge {
	ELIGIBLE, PIECES_MANQUANTES, A_COMPLETER, NON_ELIGIBLE
}
