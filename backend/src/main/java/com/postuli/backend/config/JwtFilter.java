package com.postuli.backend.config;

import java.io.IOException;
import java.util.List;

import com.postuli.backend.auth.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filtre exécuté une fois par requête, avant les contrôleurs : il lit l'en-tête
 * « Authorization: Bearer &lt;jeton&gt; » et, si le jeton est valide, indique à Spring Security qui est connecté.
 * Il ne refuse rien lui-même : s'il n'y a pas de jeton valide, la requête continue sans utilisateur,
 * et ce sont les règles de {@link SecurityConfig} qui répondent 401 si la route est protégée.
 * Pas de @Component : il est créé dans SecurityConfig, pour ne pas être enregistré deux fois.
 */
public class JwtFilter extends OncePerRequestFilter {

	private static final String PREFIXE = "Bearer ";

	private final JwtService jwtService;

	public JwtFilter(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String entete = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (entete != null && entete.startsWith(PREFIXE)) {
			jwtService.lireJeton(entete.substring(PREFIXE.length())).ifPresent(utilisateur -> {
				var authentification = new UsernamePasswordAuthenticationToken(utilisateur, null,
						List.of(new SimpleGrantedAuthority("ROLE_" + utilisateur.role().name())));
				SecurityContextHolder.getContext().setAuthentication(authentification);
			});
		}
		chain.doFilter(request, response);
	}
}
