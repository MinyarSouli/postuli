package com.postuli.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/**
 * Point d'entrée du backend Postuli.
 * UserDetailsServiceAutoConfiguration est exclue : l'authentification passe par nos jetons JWT,
 * pas par l'utilisateur « user » au mot de passe généré que Spring Boot créerait sinon.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class PostuliBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(PostuliBackendApplication.class, args);
	}

}
