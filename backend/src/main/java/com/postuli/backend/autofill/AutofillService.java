package com.postuli.backend.autofill;

import com.postuli.backend.autofill.dto.MappingDto;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.surveillance.SiteSurveille;
import com.postuli.backend.surveillance.SiteSurveilleRepository;
import java.net.URI;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Correspondance des champs des formulaires (BF24) : pour un site, ou pour l'offre d'une candidature.
 * Dit aussi si l'envoi automatique est permis : SEULEMENT pour le faux site (hôte autorisé et chemin /demo/),
 * jamais pour un vrai établissement (section 9.3 : captcha, comptes, responsabilité de l'étudiante).
 */
@Service
public class AutofillService {

	private final SiteSurveilleRepository siteRepository;
	private final FieldMappingRepository mappingRepository;
	private final OffreRepository offreRepository;
	private final Set<String> hotesFauxSite;

	public AutofillService(SiteSurveilleRepository siteRepository, FieldMappingRepository mappingRepository,
			OffreRepository offreRepository,
			@Value("${postuli.demo.hotes:localhost,127.0.0.1}") Set<String> hotesFauxSite) {
		this.siteRepository = siteRepository;
		this.mappingRepository = mappingRepository;
		this.offreRepository = offreRepository;
		this.hotesFauxSite = hotesFauxSite;
	}

	@Transactional(readOnly = true)
	public MappingDto mappingSite(Long siteId) {
		SiteSurveille site = siteRepository.findById(siteId)
				.filter(trouve -> trouve.getUrlFormulaire() != null)
				.orElseThrow(() -> new RessourceIntrouvableException("Aucun formulaire connu pour le site " + siteId + "."));
		return toDto(site, site.getUrlFormulaire());
	}

	/**
	 * Formulaire de l'établissement de l'offre. L'URL ouverte est le lien officiel de l'offre s'il mène à ce formulaire
	 * (il peut préchoisir l'appel, ex. ?appel=4), sinon l'adresse du formulaire.
	 */
	@Transactional(readOnly = true)
	public MappingDto mappingOffre(Long offreId) {
		Offre offre = offreRepository.findById(offreId)
				.filter(trouvee -> trouvee.getStatut() != StatutOffre.A_VALIDER)
				.orElseThrow(() -> new RessourceIntrouvableException("Aucune offre avec l'identifiant " + offreId + "."));
		SiteSurveille site = siteRepository
				.findByEtablissementIdAndUrlFormulaireIsNotNullOrderByIdAsc(offre.getEtablissement().getId())
				.stream().findFirst()
				.orElseThrow(() -> new RessourceIntrouvableException(
						"Aucun formulaire connu pour cet établissement : ouvre l'appel officiel."));
		String lien = offre.getLienOfficiel();
		String url = lien != null && lien.startsWith(site.getUrlFormulaire()) ? lien : site.getUrlFormulaire();
		return toDto(site, url);
	}

	@Transactional(readOnly = true)
	public List<FieldMapping> correspondances(Long siteId) {
		return mappingRepository.findBySiteIdOrderByIdAsc(siteId);
	}

	/** Vrai seulement pour une page du faux site : hôte de la liste postuli.demo.hotes ET chemin /demo/... */
	public boolean estFauxSite(String url) {
		try {
			URI adresse = URI.create(url);
			return adresse.getHost() != null && hotesFauxSite.contains(adresse.getHost())
					&& adresse.getPath() != null && adresse.getPath().startsWith("/demo/");
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	private MappingDto toDto(SiteSurveille site, String url) {
		List<MappingDto.ChampDto> champs = mappingRepository.findBySiteIdOrderByIdAsc(site.getId()).stream()
				.map(m -> new MappingDto.ChampDto(m.getChampSite(), m.getChampDossier()))
				.toList();
		return new MappingDto(site.getId(), url, estFauxSite(url), champs);
	}
}
