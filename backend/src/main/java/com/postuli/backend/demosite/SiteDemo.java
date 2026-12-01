package com.postuli.backend.demosite;

import java.util.Arrays;
import java.util.Optional;

/**
 * Les deux établissements FICTIFS du faux site « ISET Démo ». Leurs formulaires demandent les mêmes informations
 * avec des noms de champs différents (ce qui servira au remplissage automatique de la phase 17).
 */
public enum SiteDemo {
	ISET_A("ISET Démo A", "iset-a", "appel"),
	ISET_B("ISET Démo B", "iset-b", "formation");

	private final String nom;
	private final String segment;
	/** Paramètre d'URL qui préchoisit l'appel dans le formulaire (« appel » pour A, « formation » pour B). */
	private final String parametreAppel;

	SiteDemo(String nom, String segment, String parametreAppel) {
		this.nom = nom;
		this.segment = segment;
		this.parametreAppel = parametreAppel;
	}

	/** Nom affiché sur les pages, ex. « ISET Démo A ». */
	public String getNom() {
		return nom;
	}

	/** Partie de l'URL, ex. « iset-a » dans /demo/iset-a/candidature. */
	public String getSegment() {
		return segment;
	}

	/** Paramètre d'URL qui désigne l'appel dans le lien du formulaire, ex. « formation ». */
	public String getParametreAppel() {
		return parametreAppel;
	}

	/** Lien « Postuler » d'un appel, ex. /demo/iset-b/candidature?formation=3. */
	public String lienCandidature(Long appelId) {
		return "/demo/" + segment + "/candidature?" + parametreAppel + "=" + appelId;
	}

	public static Optional<SiteDemo> depuisSegment(String segment) {
		return Arrays.stream(values()).filter(site -> site.segment.equals(segment)).findFirst();
	}
}
