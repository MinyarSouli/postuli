package com.postuli.backend.autofill;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.PlaywrightException;
import com.postuli.backend.common.EnvoiAutomatiqueException;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Envoi automatique avec Playwright (navigateur Chromium sans fenêtre) : ouvre le formulaire, remplit chaque champ
 * par son attribut name, clique sur le bouton d'envoi et lit le numéro de dossier de la page de confirmation.
 * N'est appelé que par AutoSubmitService, qui vérifie avant que l'adresse est celle du faux site.
 * Le premier lancement télécharge Chromium dans le cache de Playwright (environ 150 Mo).
 */
@Slf4j
@Component
public class PlaywrightRemplisseur implements RemplisseurFormulaire {

	private static final double DELAI_MS = 15_000;

	@Override
	public String remplirEtEnvoyer(String url, Map<String, String> valeurs) {
		try (Playwright playwright = Playwright.create();
				Browser navigateur = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true))) {
			Page page = navigateur.newPage();
			page.setDefaultTimeout(DELAI_MS);
			page.navigate(url);
			valeurs.forEach((champ, valeur) -> page.fill("[name=\"" + champ + "\"]", valeur));
			page.click("form button[type=submit]");
			page.waitForSelector("#numero-dossier");
			String numero = page.textContent("#numero-dossier").trim();
			log.info("Envoi automatique réussi sur {} : dossier {}.", url, numero);
			return numero;
		} catch (PlaywrightException e) {
			throw new EnvoiAutomatiqueException("Envoi automatique impossible : " + e.getMessage(), e);
		}
	}
}
