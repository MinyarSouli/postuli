package com.postuli.backend.surveillance;

import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.common.SiteInjoignableException;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.SourceOffre;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;
import com.postuli.backend.surveillance.dto.ScanResultDto;
import com.postuli.backend.surveillance.dto.ScanResultDto.OffreDetecteeDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleRequestDto;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Le surveillant (BF20, BF21) : sites à surveiller, et scan d'une page.
 * Un scan compare l'empreinte de la page avec dernier_hash ; si elle a changé (ou au premier passage), chaque appel
 * qui contient un mot-clé et qui n'est pas déjà une offre de cet établissement devient une offre A_VALIDER, source
 * SURVEILLANT. L'administrateur la complète puis la valide (PUT /admin/offres/{id}) : elle n'est visible par les
 * étudiantes qu'une fois OUVERTE.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SurveillanceService {

	/** Domaine mis quand la page ne le donne pas : l'administrateur le corrige avant de valider. */
	static final String DOMAINE_A_PRECISER = "à préciser";

	private final SiteSurveilleRepository siteRepository;
	private final EtablissementRepository etablissementRepository;
	private final OffreRepository offreRepository;
	private final ScraperService scraper;

	@Transactional(readOnly = true)
	public List<SiteSurveilleDto> listerSites() {
		return siteRepository.findAllByOrderByIdAsc().stream().map(SurveillanceService::toDto).toList();
	}

	@Transactional
	public SiteSurveilleDto ajouterSite(SiteSurveilleRequestDto requete) {
		Etablissement etablissement = etablissementRepository.findById(requete.etablissementId())
				.orElseThrow(() -> new RessourceIntrouvableException(
						"Aucun établissement avec l'identifiant " + requete.etablissementId() + "."));
		SiteSurveille site = new SiteSurveille();
		site.setEtablissement(etablissement);
		site.setUrl(requete.url().trim());
		requete.motsCles().forEach(mot -> site.getMotsCles().add(mot.trim()));
		site.setActif(requete.actif() == null || requete.actif());
		return toDto(siteRepository.save(site));
	}

	/** Les sites actifs, pour la tâche planifiée. */
	@Transactional(readOnly = true)
	public List<Long> idsSitesActifs() {
		return siteRepository.findByActifTrueOrderByIdAsc().stream().map(SiteSurveille::getId).toList();
	}

	/** Visite la page du site maintenant (tâche planifiée, ou POST /admin/sites/{id}/scan pour la démo). */
	@Transactional
	public ScanResultDto scanner(Long siteId) {
		SiteSurveille site = siteRepository.findById(siteId)
				.orElseThrow(() -> new RessourceIntrouvableException("Aucun site surveillé avec l'identifiant " + siteId + "."));
		Document page;
		try {
			page = scraper.lire(site.getUrl());
		} catch (IOException e) {
			throw new SiteInjoignableException("Le site " + site.getUrl() + " ne répond pas : " + e.getMessage(), e);
		}
		return analyser(site, page);
	}

	/** Compare la page avec la visite précédente et crée les offres des nouveaux appels (testable sans réseau). */
	@Transactional
	public ScanResultDto analyser(SiteSurveille site, Document page) {
		String empreinte = scraper.empreinte(page);
		boolean changement = !empreinte.equals(site.getDernierHash());
		site.setDernierScan(Instant.now());
		List<OffreDetecteeDto> creees = new ArrayList<>();
		if (changement) {
			Long etablissementId = site.getEtablissement().getId();
			for (AppelDetecte appel : scraper.detecter(page, site.getMotsCles())) {
				if (offreRepository.existsByEtablissementIdAndTitreIgnoreCase(etablissementId, appel.titre())) {
					continue;
				}
				Offre offre = offreRepository.save(versOffre(appel, site));
				creees.add(new OffreDetecteeDto(offre.getId(), offre.getTitre(), offre.getStatut().name()));
			}
			site.setDernierHash(empreinte);
			log.info("Surveillant : {} a changé, {} offre(s) à valider créée(s).", site.getUrl(), creees.size());
		}
		siteRepository.save(site);
		return new ScanResultDto(site.getId(), changement, creees);
	}

	/**
	 * Offre A_VALIDER à partir de l'appel détecté. Le type est DEVINÉ à partir du texte (ingénieur, recherche,
	 * sinon mastère professionnel) et le domaine peut être « à préciser » : l'administrateur complète avant de valider.
	 */
	private static Offre versOffre(AppelDetecte appel, SiteSurveille site) {
		Offre offre = new Offre();
		offre.setEtablissement(site.getEtablissement());
		offre.setTitre(appel.titre());
		offre.setType(devinerType(appel.texte()));
		offre.setDomaine(appel.domaine() == null || appel.domaine().isBlank() ? DOMAINE_A_PRECISER : appel.domaine());
		offre.setDateLimite(appel.dateLimite());
		offre.setLienOfficiel(appel.lien() != null ? appel.lien() : site.getUrl());
		offre.setStatut(StatutOffre.A_VALIDER);
		offre.setSource(SourceOffre.SURVEILLANT);
		return offre;
	}

	static TypeOffre devinerType(String texte) {
		String normalise = ScraperService.normaliser(texte);
		if (normalise.contains("ingenieur")) {
			return TypeOffre.INGENIEUR;
		}
		if (normalise.contains("recherche")) {
			return TypeOffre.MASTERE_RECHERCHE;
		}
		return TypeOffre.MASTERE_PRO;
	}

	private static SiteSurveilleDto toDto(SiteSurveille site) {
		return new SiteSurveilleDto(site.getId(), site.getEtablissement().getId(), site.getUrl(),
				List.copyOf(site.getMotsCles()), site.getDernierScan(), site.isActif());
	}
}
