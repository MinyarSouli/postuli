package com.postuli.backend.config;

import com.postuli.backend.notification.EnvoiPush;
import com.postuli.backend.notification.FcmService;
import com.postuli.backend.notification.JournalPush;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Choisit l'envoi des notifications au démarrage : FCM si postuli.fcm.credentials (variable FIREBASE_CREDENTIALS)
 * donne le chemin d'une clé de compte de service lisible, sinon l'envoi « à blanc » dans le journal.
 */
@Slf4j
@Configuration
public class NotificationConfig {

	@Bean
	public EnvoiPush envoiPush(@Value("${postuli.fcm.credentials:}") String cheminCle) {
		if (cheminCle == null || cheminCle.isBlank()) {
			log.warn("FCM non configuré (FIREBASE_CREDENTIALS vide) : les notifications push sont seulement journalisées.");
			return new JournalPush();
		}
		try {
			return new FcmService(cheminCle);
		} catch (IOException e) {
			log.error("Clé FCM illisible ({}) : notifications push désactivées.", e.getMessage());
			return new JournalPush();
		}
	}
}
