package com.postuli.backend.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Fabrique et vérifie les jetons JWT.
 * Un jeton contient l'id de l'étudiante (subject), son email et son rôle, et il est signé avec la clé
 * secrète du serveur (variable JWT_SECRET) : personne ne peut le modifier sans que la signature devienne fausse.
 */
@Service
public class JwtService {

	private final SecretKey cle;
	private final Duration duree;

	public JwtService(@Value("${postuli.jwt.secret}") String secretBase64,
			@Value("${postuli.jwt.expiration}") Duration duree) {
		this.cle = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretBase64));
		this.duree = duree;
	}

	/** Crée un jeton signé, valable pendant la durée configurée (7 jours). */
	public String genererJeton(Etudiant etudiant) {
		Instant maintenant = Instant.now();
		return Jwts.builder()
				.subject(etudiant.getId().toString())
				.claim("email", etudiant.getEmail())
				.claim("role", etudiant.getRole().name())
				.issuedAt(Date.from(maintenant))
				.expiration(Date.from(maintenant.plus(duree)))
				.signWith(cle)
				.compact();
	}

	/**
	 * Vérifie la signature et la date d'expiration, puis lit le contenu du jeton.
	 *
	 * @return l'utilisateur du jeton, ou vide si le jeton est faux, modifié ou expiré
	 */
	public Optional<UtilisateurConnecte> lireJeton(String jeton) {
		try {
			Claims contenu = Jwts.parser().verifyWith(cle).build().parseSignedClaims(jeton).getPayload();
			return Optional.of(new UtilisateurConnecte(
					Long.valueOf(contenu.getSubject()),
					contenu.get("email", String.class),
					Role.valueOf(contenu.get("role", String.class))));
		} catch (JwtException | IllegalArgumentException e) {
			return Optional.empty();
		}
	}
}
