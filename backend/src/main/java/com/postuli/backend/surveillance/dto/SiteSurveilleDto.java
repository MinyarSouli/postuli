package com.postuli.backend.surveillance.dto;

import java.time.Instant;
import java.util.List;

/** Un site surveillé, tel que GET et POST /api/v1/admin/sites le renvoient. */
public record SiteSurveilleDto(
		Long id,
		Long etablissementId,
		String url,
		List<String> motsCles,
		Instant dernierScan,
		boolean actif) {
}
