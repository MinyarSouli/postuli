package com.postuli.backend.offre;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.notification.OffreOuverteEvent;
import com.postuli.backend.offre.dto.OffreDetailDto;
import com.postuli.backend.offre.dto.OffreRequestDto;
import com.postuli.backend.offre.dto.OffreResumeDto;
import com.postuli.backend.offre.mapper.OffreMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Règles des offres. Consultation par une étudiante : les offres A_VALIDER (détectées par le surveillant,
 * pas encore vérifiées) ne sont jamais visibles ; la liste est triée par date limite, la plus proche d'abord.
 * Création manuelle par l'administrateur.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OffreService {

	/** Date limite la plus proche d'abord, offres sans date limite à la fin, puis par id. */
	private static final Comparator<Offre> PAR_DATE_LIMITE = Comparator
			.comparing(Offre::getDateLimite, Comparator.nullsLast(Comparator.naturalOrder()))
			.thenComparing(Offre::getId);

	private final OffreRepository offreRepository;
	private final EtablissementRepository etablissementRepository;
	private final OffreMapper offreMapper;
	/** Prévient les autres parties du backend (notifications, phase 16) qu'une offre vient d'ouvrir. */
	private final ApplicationEventPublisher evenements;

	public List<OffreResumeDto> listerOffres(String domaine, TypeOffre type, String ville, boolean ouvertes) {
		return offreRepository
				.findAll(OffreSpecifications.visiblesFiltrees(domaine, type, ville, ouvertes, LocalDate.now()))
				.stream()
				.sorted(PAR_DATE_LIMITE)
				.map(offreMapper::toResumeDto)
				.toList();
	}

	public OffreDetailDto getOffre(Long id) {
		return offreRepository.findById(id)
				.filter(offre -> offre.getStatut() != StatutOffre.A_VALIDER)
				.map(offreMapper::toDetailDto)
				.orElseThrow(() -> new RessourceIntrouvableException("Aucune offre avec l'identifiant " + id + "."));
	}

	/** Création manuelle par l'administrateur (BF11) : la source est toujours MANUELLE. */
	@Transactional
	public OffreDetailDto creerOffre(OffreRequestDto requete) {
		Etablissement etablissement = etablissementRepository.findById(requete.etablissementId())
				.orElseThrow(() -> new RessourceIntrouvableException(
						"Aucun établissement avec l'identifiant " + requete.etablissementId() + "."));
		Offre offre = offreMapper.toOffre(requete, etablissement);
		offre.setSource(SourceOffre.MANUELLE);
		Offre enregistree = offreRepository.save(offre);
		if (enregistree.getStatut() == StatutOffre.OUVERTE) {
			evenements.publishEvent(new OffreOuverteEvent(enregistree.getId()));
		}
		return offreMapper.toDetailDto(enregistree);
	}

	/**
	 * Liste de l'administrateur : toutes les offres d'un statut (A_VALIDER = détectées par le surveillant, à compléter),
	 * ou toutes si [statut] est null. Contrairement à la liste de l'étudiante, les offres A_VALIDER y figurent.
	 */
	public List<OffreResumeDto> listerOffresAdmin(StatutOffre statut) {
		List<Offre> offres = statut == null
				? offreRepository.findAllByOrderByIdAsc()
				: offreRepository.findByStatutOrderByIdAsc(statut);
		return offres.stream().map(offreMapper::toResumeDto).toList();
	}

	/**
	 * Remplacement complet d'une offre par l'administrateur (PUT) : compléter une offre détectée, la valider
	 * (statut OUVERTE) ou la fermer (FERMEE). La source (MANUELLE ou SURVEILLANT) ne change pas.
	 */
	@Transactional
	public OffreDetailDto modifierOffre(Long id, OffreRequestDto requete) {
		Offre offre = offreRepository.findById(id)
				.orElseThrow(() -> new RessourceIntrouvableException("Aucune offre avec l'identifiant " + id + "."));
		Etablissement etablissement = etablissementRepository.findById(requete.etablissementId())
				.orElseThrow(() -> new RessourceIntrouvableException(
						"Aucun établissement avec l'identifiant " + requete.etablissementId() + "."));
		boolean etaitOuverte = offre.getStatut() == StatutOffre.OUVERTE;
		offreMapper.appliquer(requete, offre, etablissement);
		Offre enregistree = offreRepository.saveAndFlush(offre);
		// Notification seulement quand l'offre DEVIENT ouverte (validation), pas à chaque correction d'une offre ouverte
		if (!etaitOuverte && enregistree.getStatut() == StatutOffre.OUVERTE) {
			evenements.publishEvent(new OffreOuverteEvent(enregistree.getId()));
		}
		return offreMapper.toDetailDto(enregistree);
	}
}
