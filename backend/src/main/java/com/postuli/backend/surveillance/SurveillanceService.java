package com.postuli.backend.surveillance;

import com.postuli.backend.common.Libelles;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.common.SiteInjoignableException;
import com.postuli.backend.demosite.AdressesFauxSite;
import com.postuli.backend.demosite.SiteDemo;
import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.notification.OffreOuverteEvent;
import com.postuli.backend.offre.CibleCondition;
import com.postuli.backend.offre.ConditionOffre;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.SourceOffre;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeCondition;
import com.postuli.backend.offre.TypeOffre;
import com.postuli.backend.surveillance.dto.ScanResultDto;
import com.postuli.backend.surveillance.dto.ScanResultDto.OffreDetecteeDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleRequestDto;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.nodes.Document;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Le surveillant (BF20, BF21) : sites à surveiller, et scan d'une page.
 * Un scan compare l'empreinte de la page avec dernier_hash ; si elle a changé (ou au premier passage), chaque appel
 * qui contient un mot-clé et qui n'est pas déjà une offre de cet établissement devient une offre, source SURVEILLANT.
 * Son statut (correctif 03) :
 * - site du faux site « ISET Démo » : OUVERTE tout de suite, avec les conditions, pièces, formule et seuil lus ;
 * - autre site : OUVERTE seulement si la page donne la date limite, le domaine et au moins une licence acceptée,
 *   sinon A_VALIDER (l'administrateur complète puis valide avec PUT /admin/offres/{id}) ;
 * - date limite déjà dépassée : toujours A_VALIDER (rien à publier).
 * Une offre créée OUVERTE publie OffreOuverteEvent (notification des étudiantes concernées, BF22).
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
	private final AdressesFauxSite fauxSite;
	private final ApplicationEventPublisher evenements;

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

	/** Les sites actifs du faux site qui lisent la page des appels de [site] (ex. /demo/iset-b/...). */
	@Transactional(readOnly = true)
	public List<Long> idsSitesDemo(SiteDemo site) {
		String chemin = "/demo/" + site.getSegment() + "/";
		return siteRepository.findByActifTrueOrderByIdAsc().stream()
				.filter(s -> fauxSite.estFauxSite(s.getUrl()) && s.getUrl().contains(chemin))
				.map(SiteSurveille::getId)
				.toList();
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
			boolean demo = fauxSite.estFauxSite(site.getUrl());
			List<String> domaines = new ArrayList<>(offreRepository.domainesConnus());
			List<String> villes = new ArrayList<>(offreRepository.villesConnues());
			// Faux site : un appel est identifié par son lien « Postuler » (correctif 07) ; vrais sites : par son titre
			boolean parLien = demo && scraper.estStructuree(page);
			for (AppelDetecte appel : scraper.detecter(page, site.getMotsCles())) {
				Offre nouvelle = versOffre(appel, site, demo, domaines, villes);
				Optional<Offre> connue = parLien && appel.lien() != null
						? offreRepository.findFirstByEtablissementIdAndLienOfficielOrderByIdAsc(etablissementId, appel.lien())
						: Optional.empty();
				if (connue.isPresent()) {
					Offre existante = connue.get();
					// Offre restée A_VALIDER (détectée avant le correctif 03) : complétée et publiée si elle le peut
					if (existante.getStatut() != StatutOffre.A_VALIDER || existante.getSource() != SourceOffre.SURVEILLANT
							|| nouvelle.getStatut() != StatutOffre.OUVERTE) {
						log.info("Appel ignoré : déjà connu (offre {}) « {} ».", existante.getId(), appel.titre());
						continue;
					}
					completer(existante, nouvelle);
					Offre publiee = offreRepository.save(existante);
					log.info("Offre mise à jour {} « {} » ({}).", publiee.getId(), publiee.getTitre(), publiee.getStatut());
					evenements.publishEvent(new OffreOuverteEvent(publiee.getId()));
					creees.add(new OffreDetecteeDto(publiee.getId(), publiee.getTitre(), publiee.getStatut().name()));
					continue;
				}
				if (!parLien && offreRepository.existsByEtablissementIdAndTitreIgnoreCase(etablissementId, appel.titre())) {
					log.info("Appel ignoré : déjà connu (même titre) « {} ».", appel.titre());
					continue;
				}
				Offre offre = offreRepository.save(nouvelle);
				domaines.add(offre.getDomaine());
				log.info("Offre créée {} « {} » ({}), ville {}, domaine {}.", offre.getId(), offre.getTitre(),
						offre.getStatut(), offre.villeEffective(), offre.getDomaine());
				if (offre.getStatut() == StatutOffre.OUVERTE) {
					evenements.publishEvent(new OffreOuverteEvent(offre.getId()));
				}
				creees.add(new OffreDetecteeDto(offre.getId(), offre.getTitre(), offre.getStatut().name()));
			}
			site.setDernierHash(empreinte);
			log.info("Surveillant : {} a changé, {} offre(s) créée(s), dont {} publiée(s).", site.getUrl(), creees.size(),
					creees.stream().filter(o -> StatutOffre.OUVERTE.name().equals(o.statut())).count());
		}
		siteRepository.save(site);
		return new ScanResultDto(site.getId(), changement, creees);
	}

	/** Recopie dans [existante] tout ce que la page donne maintenant (titre, dates, conditions, statut...). */
	private static void completer(Offre existante, Offre lue) {
		existante.setTitre(lue.getTitre());
		existante.setType(lue.getType());
		existante.setDomaine(lue.getDomaine());
		existante.setVille(lue.getVille());
		existante.setDateOuverture(lue.getDateOuverture());
		existante.setDateLimite(lue.getDateLimite());
		existante.setLienOfficiel(lue.getLienOfficiel());
		existante.getConditions().clear();
		lue.getConditions().forEach(c -> existante.addCondition(new ConditionOffre(c.getType(), c.getValeur(), c.getCible())));
		existante.getPiecesRequises().clear();
		lue.getPiecesRequises().forEach(p -> existante.addPieceRequise(p.getTypeDocument()));
		existante.getFormuleScore().clear();
		existante.getFormuleScore().putAll(lue.getFormuleScore());
		existante.setSeuilAnneePrecedente(lue.getSeuilAnneePrecedente());
		existante.setStatut(lue.getStatut());
	}

	/** Remet à zéro l'empreinte des sites du faux site : le prochain scan relit toute la page (rattrapage, dev). */
	@Transactional
	public int relireSitesDemoAuProchainScan() {
		List<SiteSurveille> sites = siteRepository.findAll().stream()
				.filter(site -> fauxSite.estFauxSite(site.getUrl()) && site.getDernierHash() != null)
				.toList();
		sites.forEach(site -> site.setDernierHash(null));
		siteRepository.saveAll(sites);
		return sites.size();
	}

	/**
	 * Offre à partir de l'appel détecté. Le type est DEVINÉ à partir du texte du type de formation (ingénieur,
	 * recherche, sinon mastère professionnel) ; le domaine peut être « à préciser ». Conditions et pièces aux codes
	 * inconnus sont ignorées plutôt qu'inventées.
	 */
	private static Offre versOffre(AppelDetecte appel, SiteSurveille site, boolean demo, List<String> domaines,
			List<String> villes) {
		Offre offre = new Offre();
		offre.setEtablissement(site.getEtablissement());
		offre.setTitre(appel.titre());
		offre.setType(devinerType(appel.typeTexte() != null ? appel.typeTexte() : appel.texte()));
		// Domaine et ville ramenés à l'écriture déjà connue (« Informatique » → « informatique », correctif 06)
		String domaine = Libelles.versConnu(appel.domaine(), domaines);
		offre.setDomaine(domaine == null ? DOMAINE_A_PRECISER : domaine);
		String ville = Libelles.versConnu(appel.ville(), villes);
		// Même ville que l'établissement : rien à garder (repli sur l'établissement)
		offre.setVille(ville == null || Libelles.cle(ville).equals(Libelles.cle(site.getEtablissement().getVille()))
				? null : ville);
		offre.setDateOuverture(appel.dateOuverture());
		offre.setDateLimite(appel.dateLimite());
		offre.setLienOfficiel(appel.lien() != null ? appel.lien() : site.getUrl());
		for (AppelDetecte.ConditionLue lue : appel.conditions()) {
			versCondition(lue).ifPresent(offre::addCondition);
		}
		Set<TypeDocument> pieces = new LinkedHashSet<>();
		for (String code : appel.pieces()) {
			code(TypeDocument.class, code).ifPresent(pieces::add);
		}
		pieces.forEach(offre::addPieceRequise);
		offre.getFormuleScore().putAll(appel.formule());
		offre.setSeuilAnneePrecedente(appel.seuil());
		offre.setStatut(publiable(offre, demo) ? StatutOffre.OUVERTE : StatutOffre.A_VALIDER);
		offre.setSource(SourceOffre.SURVEILLANT);
		return offre;
	}

	/**
	 * Publiable sans administrateur : jamais si la date limite est dépassée ; toujours pour le faux site ; sinon
	 * seulement si les informations obligatoires ont été lues (date limite, domaine, au moins une licence acceptée).
	 */
	static boolean publiable(Offre offre, boolean demo) {
		if (offre.getDateLimite() != null && offre.getDateLimite().isBefore(LocalDate.now())) {
			return false;
		}
		if (demo) {
			return true;
		}
		return offre.getDateLimite() != null
				&& !DOMAINE_A_PRECISER.equals(offre.getDomaine())
				&& offre.getConditions().stream().anyMatch(c -> c.getType() == TypeCondition.LICENCE_ACCEPTEE);
	}

	/** Condition lue → ConditionOffre ; vide si le type ou la cible est inconnu, ou si la cible ne va pas avec le type. */
	private static Optional<ConditionOffre> versCondition(AppelDetecte.ConditionLue lue) {
		Optional<TypeCondition> type = code(TypeCondition.class, lue.type());
		Optional<CibleCondition> cible = lue.cible() == null ? Optional.empty() : code(CibleCondition.class, lue.cible());
		if (type.isEmpty() || (type.get() == TypeCondition.MOYENNE_MIN) != cible.isPresent()) {
			return Optional.empty();
		}
		return Optional.of(new ConditionOffre(type.get(), lue.valeur(), cible.orElse(null)));
	}

	/** Valeur d'énumération écrite sur la page (ex. « CIN »), ou vide si elle n'existe pas. */
	private static <E extends Enum<E>> Optional<E> code(Class<E> type, String code) {
		try {
			return code == null ? Optional.empty() : Optional.of(Enum.valueOf(type, code.trim()));
		} catch (IllegalArgumentException e) {
			return Optional.empty();
		}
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
