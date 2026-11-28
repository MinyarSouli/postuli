package com.postuli.backend.offre.mapper;

import com.postuli.backend.offre.ConditionOffre;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.PieceRequise;
import com.postuli.backend.offre.dto.ConditionDto;
import com.postuli.backend.offre.dto.EtablissementDto;
import com.postuli.backend.offre.dto.EtablissementResumeDto;
import com.postuli.backend.offre.dto.OffreDetailDto;
import com.postuli.backend.offre.dto.OffreResumeDto;
import org.springframework.stereotype.Component;

/**
 * Transforme les entités JPA des offres en DTO : aucune entité ne sort de l'API.
 * Doit être appelé dans une transaction, car il lit des relations LAZY (établissement, conditions, pièces).
 */
@Component
public class OffreMapper {

	public OffreResumeDto toResumeDto(Offre offre) {
		Etablissement etablissement = offre.getEtablissement();
		return new OffreResumeDto(
				offre.getId(),
				offre.getTitre(),
				offre.getType(),
				offre.getDomaine(),
				new EtablissementResumeDto(etablissement.getId(), etablissement.getNom(), etablissement.getVille()),
				offre.getNbPlaces(),
				offre.getDateOuverture(),
				offre.getDateLimite(),
				offre.getStatut(),
				offre.getUpdatedAt());
	}

	public OffreDetailDto toDetailDto(Offre offre) {
		Etablissement etablissement = offre.getEtablissement();
		return new OffreDetailDto(
				offre.getId(),
				offre.getTitre(),
				offre.getType(),
				offre.getDomaine(),
				new EtablissementDto(etablissement.getId(), etablissement.getNom(), etablissement.getVille(),
						etablissement.getSiteWeb()),
				offre.getNbPlaces(),
				offre.getDateOuverture(),
				offre.getDateLimite(),
				offre.getLienOfficiel(),
				offre.getStatut(),
				offre.getSource(),
				offre.getConditions().stream().map(this::toConditionDto).toList(),
				offre.getPiecesRequises().stream().map(PieceRequise::getTypeDocument).toList(),
				offre.getFormuleScore(),
				offre.getSeuilAnneePrecedente(),
				offre.getUpdatedAt());
	}

	private ConditionDto toConditionDto(ConditionOffre condition) {
		return new ConditionDto(condition.getId(), condition.getType(), condition.getValeur(), condition.getCible());
	}
}
