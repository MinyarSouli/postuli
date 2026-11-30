package com.postuli.backend.autofill;

import com.postuli.backend.common.EnvoiAutomatiqueException;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.FormElement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Envoi automatique par simples requêtes HTTP (Jsoup), sans navigateur (correctif 03, remplace Playwright) :
 * 1. GET de la page du formulaire : l'appel visé est déjà choisi grâce au paramètre de l'URL (?appel=, ?formation=) ;
 * 2. chaque champ est rempli par son attribut name avec les valeurs du dossier ;
 * 3. POST du formulaire (comme le bouton « Envoyer »), redirection suivie jusqu'à la page de confirmation ;
 * 4. lecture du numéro de dossier (#numero-dossier).
 * N'est appelé que par AutoSubmitService, qui vérifie avant que l'adresse est celle du faux site.
 */
@Slf4j
@Component
public class JsoupRemplisseur implements RemplisseurFormulaire {

	private final String userAgent;
	private final int delaiMs;

	public JsoupRemplisseur(@Value("${postuli.surveillance.user-agent:PostuliSurveillant/1.0}") String userAgent,
			@Value("${postuli.surveillance.delai-lecture:PT10S}") Duration delai) {
		this.userAgent = userAgent;
		this.delaiMs = (int) delai.toMillis();
	}

	@Override
	public String remplirEtEnvoyer(String url, Map<String, String> valeurs) {
		try {
			Document page = Jsoup.connect(url).userAgent(userAgent).timeout(delaiMs).get();
			FormElement formulaire = page.selectFirst("form[method=post]") instanceof FormElement trouve ? trouve : null;
			if (formulaire == null) {
				throw new EnvoiAutomatiqueException("Aucun formulaire sur la page " + url + ".", null);
			}
			for (Map.Entry<String, String> champ : valeurs.entrySet()) {
				Element element = formulaire.selectFirst("[name=\"" + champ.getKey() + "\"]");
				if (element == null) {
					throw new EnvoiAutomatiqueException("Champ « " + champ.getKey() + " » absent du formulaire.", null);
				}
				element.val(champ.getValue());
			}
			Connection.Response reponse = formulaire.submit().userAgent(userAgent).timeout(delaiMs).execute();
			Document confirmation = reponse.parse();
			Element numero = confirmation.selectFirst("#numero-dossier");
			if (numero == null) {
				// Le formulaire est revenu avec ses erreurs : on les cite pour comprendre le refus
				String erreurs = String.join(" ; ", confirmation.select(".erreur").eachText());
				throw new EnvoiAutomatiqueException("Formulaire refusé par le site : " + erreurs, null);
			}
			log.info("Envoi automatique réussi sur {} : dossier {}.", url, numero.text().trim());
			return numero.text().trim();
		} catch (IOException e) {
			throw new EnvoiAutomatiqueException("Envoi automatique impossible : " + e.getMessage(), e);
		}
	}
}
