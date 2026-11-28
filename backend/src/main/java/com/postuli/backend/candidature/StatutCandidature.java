package com.postuli.backend.candidature;

/** Statut d'une candidature (section 10) : à envoyer, envoyée (confirmée ou déclarée), puis suivi par l'étudiante. */
public enum StatutCandidature {
	A_ENVOYER, ENVOYEE_CONFIRMEE, ENVOYEE_DECLAREE, EN_ETUDE, ACCEPTEE, REFUSEE, LISTE_ATTENTE
}
