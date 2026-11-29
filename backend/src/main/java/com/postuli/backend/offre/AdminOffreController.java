package com.postuli.backend.offre;

import com.postuli.backend.offre.dto.OffreDetailDto;
import com.postuli.backend.offre.dto.OffreResumeDto;
import com.postuli.backend.offre.dto.OffreRequestDto;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

	/** GET /api/v1/admin/offres?statut=A_VALIDER → offres détectées par le surveillant (toutes sans paramètre). */
	@GetMapping
	public List<OffreResumeDto> listerOffres(@RequestParam(required = false) StatutOffre statut) {
		return offreService.listerOffresAdmin(statut);
	}

	/** PUT /api/v1/admin/offres/{id} → compléter, valider (OUVERTE) ou fermer (FERMEE) une offre. */
	@PutMapping("/{id}")
	public OffreDetailDto modifierOffre(@PathVariable Long id, @Valid @RequestBody OffreRequestDto requete) {
		return offreService.modifierOffre(id, requete);
	}
}
