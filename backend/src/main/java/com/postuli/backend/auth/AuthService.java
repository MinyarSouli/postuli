package com.postuli.backend.auth;

import java.util.Locale;

import com.postuli.backend.auth.dto.AuthResponse;
import com.postuli.backend.auth.dto.EtudiantDto;
import com.postuli.backend.auth.dto.LoginRequest;
import com.postuli.backend.auth.dto.RegisterRequest;
import com.postuli.backend.common.ConflitException;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.etudiant.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inscription et connexion des étudiantes.
 * Le mot de passe n'est jamais enregistré en clair : seul son hachage BCrypt est stocké.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

	private static final String IDENTIFIANTS_INCORRECTS = "Email ou mot de passe incorrect.";

	private final EtudiantRepository etudiantRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	/** Crée un compte ETUDIANT (jamais ADMIN) et connecte directement l'étudiante. */
	@Transactional
	public AuthResponse inscrire(RegisterRequest requete) {
		String email = normaliser(requete.email());
		if (etudiantRepository.existsByEmail(email)) {
			throw new ConflitException("Un compte existe déjà avec cet email.");
		}
		Etudiant etudiant = new Etudiant();
		etudiant.setNom(requete.nom().trim());
		etudiant.setPrenom(requete.prenom().trim());
		etudiant.setEmail(email);
		etudiant.setPasswordHash(passwordEncoder.encode(requete.motDePasse()));
		etudiant.setRole(Role.ETUDIANT);
		return reponse(etudiantRepository.save(etudiant));
	}

	/**
	 * Vérifie l'email et le mot de passe. Même message d'erreur dans les deux cas,
	 * pour ne pas révéler si un email possède un compte.
	 */
	@Transactional(readOnly = true)
	public AuthResponse connecter(LoginRequest requete) {
		Etudiant etudiant = etudiantRepository.findByEmail(normaliser(requete.email()))
				.filter(e -> passwordEncoder.matches(requete.motDePasse(), e.getPasswordHash()))
				.orElseThrow(() -> new BadCredentialsException(IDENTIFIANTS_INCORRECTS));
		return reponse(etudiant);
	}

	private AuthResponse reponse(Etudiant etudiant) {
		EtudiantDto dto = new EtudiantDto(etudiant.getId(), etudiant.getNom(), etudiant.getPrenom(),
				etudiant.getEmail(), etudiant.getRole());
		return new AuthResponse(jwtService.genererJeton(etudiant), dto);
	}

	/** Les emails sont comparés sans espaces ni majuscules : « Amira@Example.com » = « amira@example.com ». */
	private static String normaliser(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
