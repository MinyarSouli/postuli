package com.postuli.backend.offre;

import com.postuli.backend.offre.dto.OffreDetailDto;
import com.postuli.backend.offre.dto.OffreRequestDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administration des offres (BF11), utilisée depuis Postman : pas d'écran admin dans l'app.
 * Réservée au rôle ADMIN par SecurityConfig (toutes les routes /api/v1/admin/**).
 */
@RestController
@RequestMapping("/api/v1/admin/offres")
@RequiredArgsConstructor
public class AdminOffreController {

	private final OffreService offreService;

	/** POST /api/v1/admin/offres → 201 avec le détail de l'offre créée. */
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public OffreDetailDto creerOffre(@Valid @RequestBody OffreRequestDto requete) {
		return offreService.creerOffre(requete);
	}
}
