package com.postuli.backend.demosite;

import java.util.List;

/** Les 24 gouvernorats de Tunisie : villes proposées pour un appel publié sur /demo/admin (correctif 06). */
public final class GouvernoratsTunisie {

	public static final String PAR_DEFAUT = "Tunis";

	public static final List<String> LISTE = List.of(
			"Ariana", "Béja", "Ben Arous", "Bizerte", "Gabès", "Gafsa", "Jendouba", "Kairouan", "Kasserine", "Kébili",
			"Le Kef", "Mahdia", "Manouba", "Médenine", "Monastir", "Nabeul", "Sfax", "Sidi Bouzid", "Siliana", "Sousse",
			"Tataouine", "Tozeur", "Tunis", "Zaghouan");

	private GouvernoratsTunisie() {
	}
}
