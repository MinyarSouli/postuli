package com.postuli.backend.autofill;

import com.postuli.backend.auth.UtilisateurConnecte;
import com.postuli.backend.autofill.dto.MappingDto;
import com.postuli.backend.candidature.dto.CandidatureDto;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Remplissage des formulaires (BF24) et envoi automatique sur le faux site (BF25), pour l'étudiante connectée. */
@RestController
@RequiredArgsConstructor
public class AutofillController {

	private final AutofillService autofillService;
	private final AutoSubmitService autoSubmitService;

	/** GET /api/v1/autofill/mapping/{siteId} → le formulaire du site et ses correspondances de champs. */
	@GetMapping("/api/v1/autofill/mapping/{siteId}")
	public MappingDto mappingSite(@PathVariable Long siteId) {
		return autofillService.mappingSite(siteId);
	}

	/** GET /api/v1/autofill/offres/{offreId} → le formulaire de l'établissement de cette offre. */
	@GetMapping("/api/v1/autofill/offres/{offreId}")
	public MappingDto mappingOffre(@PathVariable Long offreId) {
		return autofillService.mappingOffre(offreId);
	}

	/** POST /api/v1/candidatures/{id}/envoi-automatique → la candidature passée à ENVOYEE_CONFIRMEE. */
	@PostMapping("/api/v1/candidatures/{id}/envoi-automatique")
	public CandidatureDto envoyer(@AuthenticationPrincipal UtilisateurConnecte utilisateur, @PathVariable Long id) {
		return autoSubmitService.envoyer(utilisateur.id(), id);
	}
}
