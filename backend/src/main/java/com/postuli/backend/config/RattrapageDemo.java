package com.postuli.backend.config;

import com.postuli.backend.demosite.RattrapageNumerosService;
import com.postuli.backend.surveillance.SurveillanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Rattrapage de la base de développement au démarrage (correctif 07), après le jeu de données de démonstration :
 * 1. numéros de dossier retrouvés pour les candidatures envoyées sur le faux site sans numéro ;
 * 2. empreinte des pages du faux site remise à zéro : le prochain scan relit toutes les pages d'appels (appels
 *    ignorés avant le correctif, offres restées A_VALIDER) ; aucun doublon, car un appel est identifié par son lien.
 * Les décisions déjà publiées sont alors recopiées au passage suivant du surveillant.
 */
@Slf4j
@Component
@Profile("dev")
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
public class RattrapageDemo implements CommandLineRunner {

	private final RattrapageNumerosService rattrapageNumeros;
	private final SurveillanceService surveillanceService;

	@Override
	public void run(String... args) {
		int numeros = rattrapageNumeros.rattraper();
		int sites = surveillanceService.relireSitesDemoAuProchainScan();
		log.info("Rattrapage du faux site : {} numéro(s) de dossier retrouvé(s), {} page(s) d'appels à relire.", numeros, sites);
	}
}
