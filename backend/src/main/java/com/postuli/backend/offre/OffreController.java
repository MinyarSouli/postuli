package com.postuli.backend.offre;

import java.util.List;

import com.postuli.backend.offre.dto.OffreDetailDto;
import com.postuli.backend.offre.dto.OffreResumeDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Consultation des offres par l'étudiante. Aucune logique ici : tout est délégué à {@link OffreService}. */
@RestController
@RequestMapping("/api/v1/offres")
@RequiredArgsConstructor
public class OffreController {

	private final OffreService offreService;

	/** GET /api/v1/offres?domaine=&type=&ville=&ouvertes= (tous les paramètres sont facultatifs). */
	@GetMapping
	public List<OffreResumeDto> listerOffres(
			@RequestParam(required = false) String domaine,
			@RequestParam(required = false) TypeOffre type,
			@RequestParam(required = false) String ville,
			@RequestParam(defaultValue = "false") boolean ouvertes) {
		return offreService.listerOffres(domaine, type, ville, ouvertes);
	}

	/** GET /api/v1/offres/{id} : détail avec conditions, pièces demandées et formule de score. */
	@GetMapping("/{id}")
	public OffreDetailDto getOffre(@PathVariable Long id) {
		return offreService.getOffre(id);
	}
}
