package com.postuli.backend.notification;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Rappels J−3 et J−1 envoyés par le serveur, chaque jour à l'heure de postuli.notifications.rappels.cron.
 * Désactivés par défaut (postuli.notifications.rappels-serveur: false) : sans FCM, l'app fait ces rappels
 * elle-même en notifications locales ; à activer une fois FCM configuré (sinon l'étudiante aurait les deux).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "postuli.notifications.rappels-serveur", havingValue = "true")
public class RappelScheduler {

	private final NotificationService notificationService;

	@Scheduled(cron = "${postuli.notifications.rappels.cron:0 0 8 * * *}", zone = "Africa/Tunis")
	public void envoyerRappels() {
		int nombre = notificationService.envoyerRappels(LocalDate.now());
		log.info("Rappels de date limite : {} candidature(s) concernée(s).", nombre);
	}
}
