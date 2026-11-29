package com.postuli.backend.demosite;

import java.util.Arrays;
import java.util.Optional;

/**
 * Les deux établissements FICTIFS du faux site « ISET Démo ». Leurs formulaires demandent les mêmes informations
 * avec des noms de champs différents (ce qui servira au remplissage automatique de la phase 17).
 */
public enum SiteDemo {
	ISET_A("ISET Démo A", "iset-a"),
	ISET_B("ISET Démo B", "iset-b");

	private final String nom;
	private final String segment;

	SiteDemo(String nom, String segment) {
		this.nom = nom;
		this.segment = segment;
	}

	/** Nom affiché sur les pages, ex. « ISET Démo A ». */
	public String getNom() {
		return nom;
	}

	/** Partie de l'URL, ex. « iset-a » dans /demo/iset-a/candidature. */
	public String getSegment() {
		return segment;
	}

	public static Optional<SiteDemo> depuisSegment(String segment) {
		return Arrays.stream(values()).filter(site -> site.segment.equals(segment)).findFirst();
	}
}
