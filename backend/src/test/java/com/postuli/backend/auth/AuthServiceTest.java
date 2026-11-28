package com.postuli.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.postuli.backend.auth.dto.AuthResponse;
import com.postuli.backend.auth.dto.LoginRequest;
import com.postuli.backend.auth.dto.RegisterRequest;
import com.postuli.backend.common.ConflitException;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.etudiant.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Teste les règles d'inscription et de connexion, sans base ni serveur :
 * le repository et le JwtService sont simulés (Mockito), le BCrypt est le vrai.
 * Les comptes ci-dessous sont fictifs.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private EtudiantRepository etudiantRepository;

	@Mock
	private JwtService jwtService;

	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	private AuthService authService;

	@BeforeEach
	void creerService() {
		authService = new AuthService(etudiantRepository, passwordEncoder, jwtService);
	}

	@Test
	void inscription_hacheLeMotDePasse_normaliseLEmail_etDonneLeRoleEtudiant() {
		when(etudiantRepository.existsByEmail("amira@example.com")).thenReturn(false);
		when(etudiantRepository.save(any(Etudiant.class))).thenAnswer(appel -> {
			Etudiant e = appel.getArgument(0);
			e.setId(12L);
			return e;
		});
		when(jwtService.genererJeton(any(Etudiant.class))).thenReturn("jeton-de-test");

		AuthResponse reponse = authService.inscrire(
				new RegisterRequest("Ben Salah", "Amira", "  Amira@Example.com ", "motdepasse123"));

		ArgumentCaptor<Etudiant> enregistre = ArgumentCaptor.forClass(Etudiant.class);
		verify(etudiantRepository).save(enregistre.capture());
		Etudiant etudiant = enregistre.getValue();
		assertThat(etudiant.getEmail()).isEqualTo("amira@example.com");
		assertThat(etudiant.getRole()).isEqualTo(Role.ETUDIANT);
		assertThat(etudiant.getPasswordHash()).isNotEqualTo("motdepasse123").startsWith("$2");
		assertThat(passwordEncoder.matches("motdepasse123", etudiant.getPasswordHash())).isTrue();

		assertThat(reponse.token()).isEqualTo("jeton-de-test");
		assertThat(reponse.etudiant().id()).isEqualTo(12L);
		assertThat(reponse.etudiant().role()).isEqualTo(Role.ETUDIANT);
	}

	@Test
	void inscription_emailDejaUtilise_leveConflit() {
		when(etudiantRepository.existsByEmail("amira@example.com")).thenReturn(true);

		assertThatThrownBy(() -> authService.inscrire(
				new RegisterRequest("Ben Salah", "Amira", "amira@example.com", "motdepasse123")))
				.isInstanceOf(ConflitException.class);
		verify(etudiantRepository, never()).save(any());
	}

	@Test
	void connexion_bonMotDePasse_renvoieLeJeton() {
		when(etudiantRepository.findByEmail("amira@example.com"))
				.thenReturn(Optional.of(compte("motdepasse123")));
		when(jwtService.genererJeton(any(Etudiant.class))).thenReturn("jeton-de-test");

		AuthResponse reponse = authService.connecter(new LoginRequest("AMIRA@example.com", "motdepasse123"));

		assertThat(reponse.token()).isEqualTo("jeton-de-test");
		assertThat(reponse.etudiant().email()).isEqualTo("amira@example.com");
	}

	@Test
	void connexion_mauvaisMotDePasseOuEmailInconnu_leveLaMemeErreur() {
		when(etudiantRepository.findByEmail("amira@example.com")).thenReturn(Optional.of(compte("motdepasse123")));
		when(etudiantRepository.findByEmail("inconnue@example.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> authService.connecter(new LoginRequest("amira@example.com", "mauvais-mdp")))
				.isInstanceOf(BadCredentialsException.class)
				.hasMessage("Email ou mot de passe incorrect.");
		assertThatThrownBy(() -> authService.connecter(new LoginRequest("inconnue@example.com", "motdepasse123")))
				.isInstanceOf(BadCredentialsException.class)
				.hasMessage("Email ou mot de passe incorrect.");
	}

	private Etudiant compte(String motDePasse) {
		Etudiant etudiant = new Etudiant();
		etudiant.setId(12L);
		etudiant.setNom("Ben Salah");
		etudiant.setPrenom("Amira");
		etudiant.setEmail("amira@example.com");
		etudiant.setPasswordHash(passwordEncoder.encode(motDePasse));
		etudiant.setRole(Role.ETUDIANT);
		return etudiant;
	}
}
