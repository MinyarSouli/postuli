package com.postuli.backend.surveillance;

import com.postuli.backend.surveillance.dto.ScanResultDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleRequestDto;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sites surveillés (BF20), réservés au rôle ADMIN (toutes les routes /api/v1/admin/**), utilisés depuis Postman.
 */
@RestController
@RequestMapping("/api/v1/admin/sites")
@RequiredArgsConstructor
public class SiteSurveilleController {

	private final SurveillanceService surveillanceService;

	@GetMapping
	public List<SiteSurveilleDto> lister() {
		return surveillanceService.listerSites();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public SiteSurveilleDto ajouter(@Valid @RequestBody SiteSurveilleRequestDto requete) {
		return surveillanceService.ajouterSite(requete);
	}

	/** Scan immédiat, pour la démonstration (sans attendre la tâche planifiée). */
	@PostMapping("/{id}/scan")
	public ScanResultDto scanner(@PathVariable Long id) {
		return surveillanceService.scanner(id);
	}
}
