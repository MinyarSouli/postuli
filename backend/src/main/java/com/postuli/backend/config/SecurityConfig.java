package com.postuli.backend.config;

import com.postuli.backend.auth.JwtService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Règles de sécurité de l'API :
 * - publiques : /api/v1/auth/**, /api/v1/health, /demo/** (faux site, phase 14) ;
 * - réservées à l'administrateur : /api/v1/admin/** ;
 * - tout le reste demande un jeton JWT valide.
 * Pas de session côté serveur (STATELESS) : chaque requête apporte son jeton.
 */
@Configuration
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
		http
				// CSRF protège les sites qui utilisent des cookies de session ; l'API utilise un jeton, pas de cookie.
				.csrf(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(acces -> acces
						.requestMatchers("/api/v1/auth/**", "/api/v1/health", "/api/ping", "/demo/**", "/error").permitAll()
						.requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				// 401 et 403 passent par le GlobalExceptionHandler : même format JSON que les autres erreurs.
				.exceptionHandling(erreurs -> erreurs
						.authenticationEntryPoint((requete, reponse, ex) -> resolver.resolveException(requete, reponse, null, ex))
						.accessDeniedHandler((requete, reponse, ex) -> resolver.resolveException(requete, reponse, null, ex)))
				.addFilterBefore(new JwtFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	/** BCrypt : hachage lent et salé, adapté aux mots de passe. */
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
