package com.postuli.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Point d'entrée du backend Postuli.
 * UserDetailsServiceAutoConfiguration est exclue : l'authentification passe par nos jetons JWT,
 * pas par l'utilisateur « user » au mot de passe généré que Spring Boot créerait sinon.
 * @EnableScheduling active les tâches planifiées (le surveillant, phase 15).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
public class PostuliBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(PostuliBackendApplication.class, args);
	}

}
