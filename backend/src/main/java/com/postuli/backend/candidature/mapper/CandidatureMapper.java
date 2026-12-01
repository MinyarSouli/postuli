package com.postuli.backend.candidature.mapper;

import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.dto.CandidatureDto;
import com.postuli.backend.candidature.dto.OffreCandidatureDto;
import com.postuli.backend.offre.Offre;
import org.springframework.stereotype.Component;

/** Transforme une candidature en DTO. À appeler dans une transaction (offre et établissement sont LAZY). */
@Component
public class CandidatureMapper {

	public CandidatureDto toDto(Candidature candidature) {
		Offre offre = candidature.getOffre();
		return new CandidatureDto(
				candidature.getId(),
				new OffreCandidatureDto(offre.getId(), offre.getTitre(), offre.getEtablissement().getNom(),
						offre.getDateLimite()),
				candidature.getStatut(),
				candidature.getScoreCalcule(),
				candidature.getDateEnvoi(),
				candidature.getUpdatedAt(),
				candidature.getNumeroDossier(),
				candidature.getDateDecision());
	}
}
