package com.postuli.backend.offre.mapper;

import com.postuli.backend.common.Libelles;
import com.postuli.backend.offre.ConditionOffre;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.PieceRequise;
import com.postuli.backend.offre.dto.ConditionDto;
import com.postuli.backend.offre.dto.EtablissementDto;
import com.postuli.backend.offre.dto.EtablissementResumeDto;
import com.postuli.backend.offre.dto.OffreDetailDto;
import com.postuli.backend.offre.dto.OffreRequestDto;
import com.postuli.backend.offre.dto.OffreResumeDto;
import org.springframework.stereotype.Component;

/**
 * Transforme les entités JPA des offres en DTO (aucune entité ne sort de l'API), et la requête
 * de l'administrateur en entité. Doit être appelé dans une transaction, car il lit des relations LAZY
 * (établissement, conditions, pièces).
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
				offre.villeEffective(),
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
				offre.villeEffective(),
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

	/** Crée une nouvelle entité Offre (sans id) à partir de la requête de l'administrateur. */
	public Offre toOffre(OffreRequestDto requete, Etablissement etablissement) {
		Offre offre = new Offre();
		appliquer(requete, offre, etablissement);
		return offre;
	}

	/**
	 * Remplace tout le contenu de l'offre par celui de la requête (PUT = remplacement complet) :
	 * les anciennes conditions et pièces sont retirées (orphanRemoval les efface en base).
	 */
	public void appliquer(OffreRequestDto requete, Offre offre, Etablissement etablissement) {
		offre.setEtablissement(etablissement);
		offre.setTitre(requete.titre().trim());
		offre.setType(requete.type());
		offre.setDomaine(Libelles.propre(requete.domaine()));
		offre.setVille(Libelles.propre(requete.ville()));
		offre.setNbPlaces(requete.nbPlaces());
		offre.setDateOuverture(requete.dateOuverture());
		offre.setDateLimite(requete.dateLimite());
		offre.setLienOfficiel(requete.lienOfficiel());
		offre.setStatut(requete.statut());
		offre.setSeuilAnneePrecedente(requete.seuilAnneePrecedente());
		offre.getFormuleScore().clear();
		if (requete.formuleScore() != null) {
			offre.getFormuleScore().putAll(requete.formuleScore());
		}
		offre.getConditions().clear();
		if (requete.conditions() != null) {
			requete.conditions().forEach(c -> offre.addCondition(new ConditionOffre(c.type(), c.valeur().trim(), c.cible())));
		}
		offre.getPiecesRequises().clear();
		if (requete.piecesRequises() != null) {
			requete.piecesRequises().forEach(offre::addPieceRequise);
		}
	}

	private ConditionDto toConditionDto(ConditionOffre condition) {
		return new ConditionDto(condition.getId(), condition.getType(), condition.getValeur(), condition.getCible());
	}
}
