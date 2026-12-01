package com.postuli.backend.notification;

import java.util.Map;

/**
 * Une notification à envoyer aux téléphones : titre et texte affichés, plus des données pour l'app
 * (ex. type = NOUVELLE_OFFRE, offreId = 12) qui lui permettent d'ouvrir le bon écran.
 */
public record MessagePush(String titre, String corps, Map<String, String> donnees) {

	public static final String NOUVELLE_OFFRE = "NOUVELLE_OFFRE";
	public static final String RAPPEL_DATE_LIMITE = "RAPPEL_DATE_LIMITE";
	public static final String ENVOI_CONFIRME = "ENVOI_CONFIRME";
	public static final String DECISION = "DECISION";
}
