package com.postuli.backend.surveillance;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tâche planifiée du surveillant (BF21) : visite chaque site actif à intervalle régulier.
 * Intervalle et premier délai réglables dans application.yml (postuli.surveillance.intervalle, .delai-initial,
 * au format ISO-8601 : PT15M = 15 minutes). Désactivée pendant les tests (postuli.surveillance.active: false).
 * Un site qui ne répond pas n'empêche pas de visiter les suivants.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "postuli.surveillance.active", havingValue = "true", matchIfMissing = true)
public class SurveillanceScheduler {

	private final SurveillanceService surveillanceService;
	private final ResultatsService resultatsService;

	@Scheduled(fixedDelayString = "${postuli.surveillance.intervalle:PT15M}",
			initialDelayString = "${postuli.surveillance.delai-initial:PT1M}")
	public void visiterLesSites() {
		for (Long siteId : surveillanceService.idsSitesActifs()) {
			try {
				surveillanceService.scanner(siteId);
			} catch (RuntimeException e) {
				log.warn("Surveillant : scan du site {} impossible : {}", siteId, e.getMessage());
			}
		}
		// Correctif 06 : décisions publiées sur les pages Résultats
		for (Long siteId : resultatsService.idsSitesAvecResultats()) {
			try {
				resultatsService.scanner(siteId);
			} catch (RuntimeException e) {
				log.warn("Surveillant : lecture des résultats du site {} impossible : {}", siteId, e.getMessage());
			}
		}
	}
}
