package com.postuli.backend.notification;

import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * Envoi « à blanc » quand FCM n'est pas configuré (pas de variable FIREBASE_CREDENTIALS) : la notification
 * est écrite dans le journal, rien ne part. Le reste du backend fonctionne normalement.
 */
@Slf4j
public class JournalPush implements EnvoiPush {

	@Override
	public int envoyer(List<String> jetons, MessagePush message) {
		log.info("Notification NON envoyée (FCM non configuré) : « {} » vers {} téléphone(s).", message.titre(), jetons.size());
		return 0;
	}
}
