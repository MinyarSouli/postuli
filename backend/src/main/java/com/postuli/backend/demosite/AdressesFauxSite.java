package com.postuli.backend.demosite;

import java.net.URI;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Reconnaît une adresse du faux site « ISET Démo » : hôte de la liste postuli.demo.hotes ET chemin /demo/...
 * Partagé par le surveillant (publication automatique des appels de démonstration) et par le remplissage
 * (envoi automatique). Un vrai établissement n'est jamais reconnu.
 */
@Component
public class AdressesFauxSite {

	private final Set<String> hotes;

	public AdressesFauxSite(@Value("${postuli.demo.hotes:localhost,127.0.0.1}") Set<String> hotes) {
		this.hotes = hotes;
	}

	public boolean estFauxSite(String url) {
		if (url == null) {
			return false;
		}
		try {
			URI adresse = URI.create(url);
			return adresse.getHost() != null && hotes.contains(adresse.getHost())
					&& adresse.getPath() != null && adresse.getPath().startsWith("/demo/");
		} catch (IllegalArgumentException e) {
			return false;
		}
	}
}
