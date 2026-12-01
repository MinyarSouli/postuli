package com.postuli.backend.candidature;

import java.util.List;

import com.postuli.backend.auth.UtilisateurConnecte;
import com.postuli.backend.candidature.dto.BatchRequestDto;
import com.postuli.backend.candidature.dto.BatchResultDto;
import com.postuli.backend.candidature.dto.CandidatureDto;
import com.postuli.backend.candidature.dto.CandidatureRequestDto;
import com.postuli.backend.candidature.dto.StatutRequestDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Candidatures de l'étudiante connectée (identifiée par son jeton). Toute la logique est dans {@link CandidatureService}. */
@RestController
@RequestMapping("/api/v1/candidatures")
@RequiredArgsConstructor
public class CandidatureController {

	private final CandidatureService candidatureService;

	/** GET /api/v1/candidatures → 200, la date limite la plus proche d'abord. */
	@GetMapping
	public List<CandidatureDto> lister(@AuthenticationPrincipal UtilisateurConnecte utilisateur) {
		return candidatureService.listerCandidatures(utilisateur.id());
	}

	/** POST /api/v1/candidatures → 201 (A_ENVOYER, ou ENVOYEE_CONFIRMEE si envoyée au faux site). */
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CandidatureDto postuler(@AuthenticationPrincipal UtilisateurConnecte utilisateur,
			@Valid @RequestBody CandidatureRequestDto requete) {
		return candidatureService.postuler(utilisateur.id(), requete);
	}

	/** POST /api/v1/candidatures/batch → 200 avec les candidatures créées et les échecs. */
	@PostMapping("/batch")
	public BatchResultDto postulerPlusieurs(@AuthenticationPrincipal UtilisateurConnecte utilisateur,
			@Valid @RequestBody BatchRequestDto requete) {
		return candidatureService.postulerPlusieurs(utilisateur.id(), requete);
	}

	/** PATCH /api/v1/candidatures/{id}/statut → 200, ou 422 si le changement est interdit. */
	@PatchMapping("/{id}/statut")
	public CandidatureDto changerStatut(@AuthenticationPrincipal UtilisateurConnecte utilisateur,
			@PathVariable Long id, @Valid @RequestBody StatutRequestDto requete) {
		return candidatureService.changerStatut(utilisateur.id(), id, requete.statut(), requete.numeroDossier());
	}
}
