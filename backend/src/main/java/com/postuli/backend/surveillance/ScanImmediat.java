package com.postuli.backend.surveillance;

import com.postuli.backend.demosite.AppelDemoPublieEvent;
import com.postuli.backend.demosite.DecisionDemoEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Détection immédiate (correctif 03) : quand un appel est publié sur /demo/admin, la page des appels de ce site
 * est scannée tout de suite, sans attendre la tâche planifiée.
 * - AFTER_COMMIT : l'appel est déjà en base quand la page est lue ;
 * - @Async : la page d'administration répond sans attendre la fin du scan.
 * Correctif 06 : de même, une décision prise sur /demo/admin fait lire tout de suite la page Résultats du site.
 * Désactivé avec la tâche planifiée (postuli.surveillance.active: false, pendant les tests).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "postuli.surveillance.active", havingValue = "true", matchIfMissing = true)
public class ScanImmediat {

	private final SurveillanceService surveillanceService;
	private final ResultatsService resultatsService;

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void appelPublie(AppelDemoPublieEvent evenement) {
		for (Long siteId : surveillanceService.idsSitesDemo(evenement.site())) {
			log.info("Scan immédiat du site {} (appel publié sur {}).", siteId, evenement.site().getNom());
			try {
				surveillanceService.scanner(siteId);
			} catch (RuntimeException e) {
				log.warn("Surveillant : scan immédiat du site {} impossible : {}", siteId, e.getMessage());
			}
		}
	}

	/** Correctif 06 : une décision sur /demo/admin → lecture immédiate de la page Résultats du site. */
	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void decisionPrise(DecisionDemoEvent evenement) {
		for (Long siteId : surveillanceService.idsSitesDemo(evenement.site())) {
			log.info("Lecture immédiate des résultats du site {} (décision prise sur {}).", siteId, evenement.site().getNom());
			try {
				resultatsService.scanner(siteId);
			} catch (RuntimeException e) {
				log.warn("Surveillant : lecture immédiate des résultats du site {} impossible : {}", siteId, e.getMessage());
			}
		}
	}
}
