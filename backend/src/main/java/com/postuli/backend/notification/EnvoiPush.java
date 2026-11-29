package com.postuli.backend.notification;

import java.util.List;

/**
 * Envoi des notifications push. Deux implémentations, choisies au démarrage (NotificationConfig) :
 * FcmService (Firebase Cloud Messaging, si la clé du compte de service est fournie) ou JournalPush
 * (FCM non configuré : la notification est seulement écrite dans le journal).
 */
public interface EnvoiPush {

	/** Envoie le message à ces jetons de téléphones ; renvoie le nombre de téléphones atteints. */
	int envoyer(List<String> jetons, MessagePush message);
}
