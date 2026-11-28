package com.postuli.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.Role;
import org.junit.jupiter.api.Test;

/** Vérifie qu'un jeton se relit, et qu'un jeton modifié, signé avec une autre clé ou expiré est refusé. */
class JwtServiceTest {

	/** Clés FACTICES (texte lisible encodé en Base64, 64 octets), réservées à ce test. */
	private static final String CLE_TEST =
			"Y2xlLWZhY3RpY2UtZGVzLXRlc3RzLXBvc3R1bGktaDItZWxsZS1uZS1wcm90ZWdlLXJpZW4tZHUtdG91dC1vaw==";
	private static final String AUTRE_CLE_TEST =
			"YXV0cmUtY2xlLWZhY3RpY2UtcG91ci1sZXMtdGVzdHMtcG9zdHVsaS1lbGxlLW5lLXByb3RlZ2UtcmllbiEhISE=";

	private final JwtService jwtService = new JwtService(CLE_TEST, Duration.ofDays(7));

	@Test
	void jetonGenere_seRelitAvecIdEmailEtRole() {
		String jeton = jwtService.genererJeton(etudiant());

		assertThat(jwtService.lireJeton(jeton))
				.contains(new UtilisateurConnecte(12L, "amira@example.com", Role.ETUDIANT));
	}

	@Test
	void jetonModifie_autreCle_ouExpire_estRefuse() {
		String jeton = jwtService.genererJeton(etudiant());
		String modifie = jeton.substring(0, jeton.length() - 2) + (jeton.endsWith("AA") ? "BB" : "AA");
		String autreCle = new JwtService(AUTRE_CLE_TEST, Duration.ofDays(7)).genererJeton(etudiant());
		String expire = new JwtService(CLE_TEST, Duration.ofSeconds(-1)).genererJeton(etudiant());

		assertThat(jwtService.lireJeton(modifie)).isEmpty();
		assertThat(jwtService.lireJeton(autreCle)).isEmpty();
		assertThat(jwtService.lireJeton(expire)).isEmpty();
		assertThat(jwtService.lireJeton("pas-un-jeton")).isEmpty();
	}

	private Etudiant etudiant() {
		Etudiant etudiant = new Etudiant();
		etudiant.setId(12L);
		etudiant.setEmail("amira@example.com");
		etudiant.setRole(Role.ETUDIANT);
		return etudiant;
	}
}
