package com.postuli.backend.dossier;

import com.postuli.backend.auth.UtilisateurConnecte;
import com.postuli.backend.dossier.dto.DocumentDto;
import com.postuli.backend.dossier.dto.DossierDto;
import com.postuli.backend.dossier.dto.DossierRequestDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Dossier unique de l'étudiante connectée. L'étudiante vient toujours du jeton (@AuthenticationPrincipal),
 * jamais d'un identifiant dans l'URL : impossible de lire le dossier d'une autre.
 */
@RestController
@RequestMapping("/api/v1/dossier")
@RequiredArgsConstructor
public class DossierController {

	private final DossierService dossierService;
	private final DocumentService documentService;

	/** GET /api/v1/dossier → 200 avec le dossier, ses documents et sa complétude. */
	@GetMapping
	public DossierDto getDossier(@AuthenticationPrincipal UtilisateurConnecte utilisateur) {
		return dossierService.getDossier(utilisateur.id());
	}

	/** PUT /api/v1/dossier → 200 avec le dossier enregistré (version + 1). */
	@PutMapping
	public DossierDto enregistrer(@AuthenticationPrincipal UtilisateurConnecte utilisateur,
			@Valid @RequestBody DossierRequestDto requete) {
		return dossierService.enregistrer(utilisateur.id(), requete);
	}

	/** POST /api/v1/dossier/documents (multipart : type + fichier) → 201 avec les métadonnées du document. */
	@PostMapping("/documents")
	@ResponseStatus(HttpStatus.CREATED)
	public DocumentDto televerser(@AuthenticationPrincipal UtilisateurConnecte utilisateur,
			@RequestParam("type") TypeDocument type, @RequestParam("fichier") MultipartFile fichier) {
		return documentService.televerser(utilisateur.id(), type, fichier);
	}

	/** DELETE /api/v1/dossier/documents/{id} → 204, ou 404 si le document n'est pas dans son dossier. */
	@DeleteMapping("/documents/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimer(@AuthenticationPrincipal UtilisateurConnecte utilisateur, @PathVariable Long id) {
		documentService.supprimer(utilisateur.id(), id);
	}
}
