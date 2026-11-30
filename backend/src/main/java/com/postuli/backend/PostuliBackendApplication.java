package com.postuli.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Point d'entrée du backend Postuli.
 * UserDetailsServiceAutoConfiguration est exclue : l'authentification passe par nos jetons JWT,
 * pas par l'utilisateur « user » au mot de passe généré que Spring Boot créerait sinon.
 * @EnableScheduling active les tâches planifiées (le surveillant, phase 15) ; @EnableAsync permet le scan immédiat
 * en arrière-plan après la publication d'un appel sur le faux site (correctif 03).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
@EnableAsync
public class PostuliBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(PostuliBackendApplication.class, args);
	}

}
