package com.postuli.backend.common;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Point de contrôle : permet de vérifier que le serveur est démarré et répond (navigateur, Postman, téléphone).
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

	@GetMapping("/health")
	public Map<String, String> health() {
		return Map.of("status", "UP");
	}
}
