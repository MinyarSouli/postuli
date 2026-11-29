package com.postuli.backend.notification;

import com.postuli.backend.etudiant.EtudiantRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Jetons FCM des téléphones (POST /api/v1/devices). Un jeton appartient à UN téléphone : s'il existait déjà
 * (même téléphone, autre compte connecté depuis), il passe à l'étudiante qui vient de l'envoyer.
 */
@Service
@RequiredArgsConstructor
public class DeviceService {

	private final DeviceTokenRepository deviceTokenRepository;
	private final EtudiantRepository etudiantRepository;

	@Transactional
	public void enregistrer(Long etudiantId, String jeton) {
		String propre = jeton.trim();
		DeviceToken device = deviceTokenRepository.findByToken(propre).orElseGet(() -> {
			DeviceToken nouveau = new DeviceToken();
			nouveau.setToken(propre);
			return nouveau;
		});
		device.setEtudiant(etudiantRepository.getReferenceById(etudiantId));
		// Date mise à jour même si rien d'autre ne change (contrat : « sa date updatedAt est mise à jour »)
		device.setUpdatedAt(Instant.now());
		deviceTokenRepository.save(device);
	}
}
