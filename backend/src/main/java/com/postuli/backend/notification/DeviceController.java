package com.postuli.backend.notification;

import com.postuli.backend.auth.UtilisateurConnecte;
import com.postuli.backend.notification.dto.DeviceRequestDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Enregistrement du jeton FCM du téléphone de l'étudiante connectée (identifiée par son JWT). */
@RestController
@RequiredArgsConstructor
public class DeviceController {

	private final DeviceService deviceService;

	/** POST /api/v1/devices → 204. */
	@PostMapping("/api/v1/devices")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void enregistrer(@AuthenticationPrincipal UtilisateurConnecte utilisateur, @Valid @RequestBody DeviceRequestDto requete) {
		deviceService.enregistrer(utilisateur.id(), requete.token());
	}
}
