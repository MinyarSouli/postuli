package com.postuli.backend.demosite;

/**
 * Décision de l'établissement sur une candidature reçue par le faux site (correctif 06). Les noms sont ceux des
 * statuts de candidature de Postuli (BF18), pour que le surveillant les recopie tels quels.
 */
public enum DecisionDemo {
	ACCEPTEE("Acceptée", "Accepter"),
	REFUSEE("Refusée", "Refuser"),
	LISTE_ATTENTE("Liste d'attente", "Liste d'attente");

	private final String libelle;
	private final String action;

	DecisionDemo(String libelle, String action) {
		this.libelle = libelle;
		this.action = action;
	}

	/** Décision publiée, ex. « Acceptée ». */
	public String getLibelle() {
		return libelle;
	}

	/** Texte du bouton sur /demo/admin, ex. « Accepter ». */
	public String getAction() {
		return action;
	}
}
