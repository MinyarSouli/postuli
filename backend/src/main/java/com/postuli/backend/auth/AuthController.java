package com.postuli.backend.auth;

import com.postuli.backend.auth.dto.AuthResponse;
import com.postuli.backend.auth.dto.LoginRequest;
import com.postuli.backend.auth.dto.RegisterRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Routes publiques d'inscription et de connexion. Toute la logique est dans {@link AuthService}. */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	/** POST /api/v1/auth/register → 201 avec le jeton (l'étudiante est connectée directement). */
	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public AuthResponse inscrire(@Valid @RequestBody RegisterRequest requete) {
		return authService.inscrire(requete);
	}

	/** POST /api/v1/auth/login → 200 avec le jeton, ou 401 si les identifiants sont incorrects. */
	@PostMapping("/login")
	public AuthResponse connecter(@Valid @RequestBody LoginRequest requete) {
		return authService.connecter(requete);
	}
}
