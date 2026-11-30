package com.postuli.backend.common;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/ping, sans jeton (correctif 04) : l'app de debug sonde les adresses du réseau local pour trouver le PC.
 * La réponse {"app":"postuli"} prouve que c'est bien ce serveur, et pas un autre appareil qui répond sur le port 8080.
 */
@RestController
public class PingController {

	@GetMapping("/api/ping")
	public Map<String, String> ping() {
		return Map.of("app", "postuli");
	}
}
