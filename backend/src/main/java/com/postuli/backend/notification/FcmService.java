package com.postuli.backend.notification;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * Envoi des notifications par Firebase Cloud Messaging (Firebase Admin SDK).
 * La clé du compte de service est un fichier JSON dont le CHEMIN est donné par la variable d'environnement
 * FIREBASE_CREDENTIALS : le fichier n'est jamais dans le dépôt (.gitignore).
 */
@Slf4j
public class FcmService implements EnvoiPush {

	/** FCM accepte au plus 500 jetons par envoi groupé. */
	private static final int TAILLE_MAX_LOT = 500;

	private final FirebaseMessaging messaging;

	public FcmService(String cheminCle) throws IOException {
		try (InputStream cle = new FileInputStream(cheminCle)) {
			FirebaseOptions options = FirebaseOptions.builder().setCredentials(GoogleCredentials.fromStream(cle)).build();
			FirebaseApp app = FirebaseApp.getApps().isEmpty() ? FirebaseApp.initializeApp(options) : FirebaseApp.getInstance();
			this.messaging = FirebaseMessaging.getInstance(app);
		}
		log.info("Notifications push : FCM configuré.");
	}

	@Override
	public int envoyer(List<String> jetons, MessagePush message) {
		int atteints = 0;
		for (int debut = 0; debut < jetons.size(); debut += TAILLE_MAX_LOT) {
			List<String> lot = jetons.subList(debut, Math.min(jetons.size(), debut + TAILLE_MAX_LOT));
			MulticastMessage multicast = MulticastMessage.builder()
					.addAllTokens(lot)
					.setNotification(Notification.builder().setTitle(message.titre()).setBody(message.corps()).build())
					.putAllData(message.donnees())
					.build();
			try {
				BatchResponse reponse = messaging.sendEachForMulticast(multicast);
				atteints += reponse.getSuccessCount();
			} catch (FirebaseMessagingException e) {
				log.warn("Envoi FCM impossible : {}", e.getMessage());
			}
		}
		return atteints;
	}
}
