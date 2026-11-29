package com.postuli.backend.surveillance.dto;

import java.util.List;

/** Résultat d'un scan (POST /api/v1/admin/sites/{id}/scan) : la page a-t-elle changé, quelles offres ont été créées. */
public record ScanResultDto(
		Long siteId,
		boolean changementDetecte,
		List<OffreDetecteeDto> offresCreees) {

	/** Offre créée par le surveillant, au statut A_VALIDER (l'administrateur la complète puis la valide). */
	public record OffreDetecteeDto(Long id, String titre, String statut) {
	}
}
