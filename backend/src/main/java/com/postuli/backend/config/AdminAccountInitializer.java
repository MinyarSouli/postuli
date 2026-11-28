package com.postuli.backend.config;

import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.etudiant.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crée le compte administrateur au démarrage s'il n'existe pas encore (section 10 du cahier des charges).
 * Le mot de passe vient de la variable d'environnement ADMIN_PASSWORD : il n'est écrit dans aucun fichier.
 * Si le compte existe déjà, rien n'est modifié.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements CommandLineRunner {

	private final EtudiantRepository etudiantRepository;
	private final PasswordEncoder passwordEncoder;

	@Value("${postuli.admin.email}")
	private String email;

	@Value("${postuli.admin.password:}")
	private String motDePasse;

	@Override
	@Transactional
	public void run(String... args) {
		if (etudiantRepository.existsByEmail(email)) {
			return;
		}
		if (motDePasse == null || motDePasse.isBlank()) {
			log.warn("ADMIN_PASSWORD n'est pas définie : le compte administrateur {} n'a pas été créé.", email);
			return;
		}
		Etudiant admin = new Etudiant();
		admin.setNom("Administrateur");
		admin.setPrenom("Postuli");
		admin.setEmail(email);
		admin.setPasswordHash(passwordEncoder.encode(motDePasse));
		admin.setRole(Role.ADMIN);
		etudiantRepository.save(admin);
		log.info("Compte administrateur {} créé.", email);
	}
}
