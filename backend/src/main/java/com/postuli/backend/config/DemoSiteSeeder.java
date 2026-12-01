package com.postuli.backend.config;

import com.postuli.backend.autofill.FieldMapping;
import com.postuli.backend.autofill.FieldMappingRepository;
import com.postuli.backend.demosite.AppelDemo;
import com.postuli.backend.demosite.AppelDemoRepository;
import com.postuli.backend.demosite.SiteDemo;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.surveillance.SiteSurveille;
import com.postuli.backend.surveillance.SiteSurveilleRepository;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Données FICTIVES du faux site « ISET Démo », chargées avec le profil "dev" :
 * - phase 14 : deux appels pour ISET Démo A, un pour ISET Démo B (si aucun appel n'existe) ;
 * - phase 17 : les établissements « ISET Démo A / B (fictif) », leur site surveillé (page des appels + formulaire)
 *   et la correspondance des champs de leurs formulaires (si l'établissement n'existe pas encore) ;
 * - correctif 03 : ISET Démo B a maintenant sa page d'appels ; une base créée avant (site B inactif, pointé sur le
 *   formulaire) est mise à niveau au démarrage ;
 * - correctif 06 : chaque site a sa page Résultats (/demo/iset-a/resultats, /demo/iset-b/resultats), ajoutée aussi
 *   à une base créée avant.
 * Les adresses partent de postuli.demo.url-base (http://localhost:8080 par défaut) ; l'app remplace « localhost »
 * par l'adresse du PC qu'elle connaît.
 */
@Slf4j
@Component
@Profile("dev")
@Order(Ordered.LOWEST_PRECEDENCE - 10)
@RequiredArgsConstructor
public class DemoSiteSeeder implements CommandLineRunner {

	/** Champs du dossier dans l'ordre : nom, prénom, email, CIN, naissance, téléphone, licence, moyennes L1 à L3. */
	private static final List<String> CHAMPS_DOSSIER = List.of(
			"nom", "prenom", "email", "cin", "dateNaissance", "telephone", "licence", "moyL1", "moyL2", "moyL3");
	private static final List<String> CHAMPS_ISET_A = List.of(
			"nom", "prenom", "email", "cin", "dateNaissance", "telephone", "licence", "moyenneL1", "moyenneL2", "moyenneL3");
	private static final List<String> CHAMPS_ISET_B = List.of(
			"nomFamille", "prenomCandidat", "courriel", "numCin", "naissance", "tel", "diplome", "moy1", "moy2", "moy3");

	private final AppelDemoRepository appelRepository;
	private final EtablissementRepository etablissementRepository;
	private final SiteSurveilleRepository siteRepository;
	private final FieldMappingRepository mappingRepository;

	@Value("${postuli.demo.url-base:http://localhost:8080}")
	private String urlBase;

	@Override
	@Transactional
	public void run(String... args) {
		chargerAppels();
		chargerFormulaires();
		activerSiteB();
		ajouterPagesResultats();
	}

	private void chargerAppels() {
		if (appelRepository.count() > 0) {
			return;
		}
		LocalDate aujourdhui = LocalDate.now();
		appelRepository.save(new AppelDemo(SiteDemo.ISET_A, "Mastère professionnel en génie logiciel (fictif)",
				"informatique", "Mastère professionnel", aujourdhui.plusDays(30),
				"Appel de démonstration : aucune candidature réelle n'est traitée."));
		appelRepository.save(new AppelDemo(SiteDemo.ISET_A, "Mastère de recherche en données (fictif)",
				"informatique", "Mastère de recherche", aujourdhui.plusDays(45), null));
		appelRepository.save(new AppelDemo(SiteDemo.ISET_B, "Cycle ingénieur en informatique (fictif)",
				"informatique", "Cycle ingénieur", aujourdhui.plusDays(20), null));
		log.info("Faux site ISET Démo : 3 appels fictifs chargés.");
	}

	private void chargerFormulaires() {
		if (etablissementRepository.existsByNom("ISET Démo A (fictif)")) {
			return;
		}
		Etablissement a = etablissementRepository.save(new Etablissement("ISET Démo A (fictif)", "Nabeul", urlBase + "/demo"));
		Etablissement b = etablissementRepository.save(new Etablissement("ISET Démo B (fictif)", "Tunis", urlBase + "/demo"));

		SiteSurveille siteA = site(a, urlBase + "/demo/iset-a/appels", urlBase + "/demo/iset-a/candidature", true);
		SiteSurveille siteB = site(b, urlBase + "/demo/iset-b/appels", urlBase + "/demo/iset-b/candidature", true);
		correspondances(siteA, CHAMPS_ISET_A);
		correspondances(siteB, CHAMPS_ISET_B);
		log.info("Faux site ISET Démo : établissements, sites et correspondances des champs chargés.");
	}

	/** Base créée avant le correctif 03 : le site B surveillait son formulaire et était inactif. */
	private void activerSiteB() {
		String ancienneUrl = urlBase + "/demo/iset-b/candidature";
		siteRepository.findAll().stream()
				.filter(site -> ancienneUrl.equals(site.getUrl()))
				.forEach(site -> {
					site.setUrl(urlBase + "/demo/iset-b/appels");
					site.setActif(true);
					siteRepository.save(site);
					log.info("Faux site ISET Démo : le site B surveille maintenant sa page d'appels.");
				});
	}

	/** Correctif 06 : page Résultats de chaque site du faux site (base neuve ou créée avant). */
	private void ajouterPagesResultats() {
		siteRepository.findAll().stream()
				.filter(site -> site.getUrlResultats() == null && site.getUrl() != null)
				.forEach(site -> {
					String segment = site.getUrl().startsWith(urlBase + "/demo/iset-a/") ? "iset-a"
							: site.getUrl().startsWith(urlBase + "/demo/iset-b/") ? "iset-b" : null;
					if (segment != null) {
						site.setUrlResultats(urlBase + "/demo/" + segment + "/resultats");
						siteRepository.save(site);
						log.info("Faux site ISET Démo : page Résultats ajoutée au site {}.", site.getUrl());
					}
				});
	}

	private SiteSurveille site(Etablissement etablissement, String url, String urlFormulaire, boolean actif) {
		SiteSurveille site = new SiteSurveille();
		site.setEtablissement(etablissement);
		site.setUrl(url);
		site.getMotsCles().addAll(List.of("mastère", "cycle ingénieur"));
		site.setActif(actif);
		site.setUrlFormulaire(urlFormulaire);
		return siteRepository.save(site);
	}

	private void correspondances(SiteSurveille site, List<String> champsSite) {
		for (int i = 0; i < champsSite.size(); i++) {
			mappingRepository.save(new FieldMapping(site, champsSite.get(i), CHAMPS_DOSSIER.get(i)));
		}
	}
}
