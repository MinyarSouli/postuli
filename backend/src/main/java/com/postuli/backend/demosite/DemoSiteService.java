package com.postuli.backend.demosite;

import com.postuli.backend.common.Libelles;
import com.postuli.backend.common.RegleMetierException;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.demosite.dto.AppelVue;
import com.postuli.backend.demosite.dto.CandidatureVue;
import com.postuli.backend.demosite.dto.FormulaireAppel;
import com.postuli.backend.demosite.dto.ResultatVue;
import com.postuli.backend.offre.OffreRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logique du faux site « ISET Démo » : appels publiés, candidatures reçues et confirmations.
 * Tout ce qu'il contient est FICTIF : il sert aux tests du surveillant (phase 15) et du remplissage (phase 17).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DemoSiteService {

	private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final int LONGUEUR_NUMERO = 6;

	private final AppelDemoRepository appelRepository;
	private final CandidatureDemoRepository candidatureRepository;
	private final ApplicationEventPublisher evenements;
	private final OffreRepository offreRepository;
	private final SecureRandom aleatoire = new SecureRandom();

	@Transactional(readOnly = true)
	public List<AppelVue> listerAppels(SiteDemo site) {
		LocalDate aujourdhui = LocalDate.now();
		return appelRepository.findBySiteOrderByDateLimiteAscIdAsc(site).stream()
				.map(appel -> AppelVue.depuis(appel, aujourdhui))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<AppelVue> listerTousLesAppels() {
		LocalDate aujourdhui = LocalDate.now();
		return appelRepository.findAllByOrderByPublieLeDesc().stream()
				.map(appel -> AppelVue.depuis(appel, aujourdhui))
				.toList();
	}

	/**
	 * Enregistre un appel publié sur /demo/admin, avec ses conditions, pièces, formule et seuil (FICTIFS),
	 * puis publie AppelDemoPublieEvent : le surveillant scanne la page des appels de ce site tout de suite.
	 */
	@Transactional
	public AppelVue publierAppel(FormulaireAppel formulaire) {
		// « Informatique » saisi alors que « informatique » existe : on garde l'écriture connue (pas de doublon)
		String domaine = Libelles.versConnu(formulaire.getDomaine(), domainesConnus());
		AppelDemo appel = new AppelDemo(formulaire.getSite(), formulaire.getTitre().trim(),
				domaine, formulaire.getTypeFormation().trim(), formulaire.getDateLimite(),
				formulaire.getDescription() == null || formulaire.getDescription().isBlank()
						? null : formulaire.getDescription().trim());
		appel.setVille(formulaire.getVille());
		appel.getLicences().addAll(formulaire.listeLicences());
		if (formulaire.getMoyenneMin() != null) {
			appel.setMoyenneMin(formulaire.getMoyenneMin());
			appel.setCibleMoyenne(formulaire.getCibleMoyenne());
		}
		appel.setRedoublementsMax(formulaire.getRedoublementsMax());
		if (formulaire.getPieces() != null) {
			appel.getPieces().addAll(formulaire.getPieces());
		}
		appel.setCoefL1(formulaire.getCoefL1());
		appel.setCoefL2(formulaire.getCoefL2());
		appel.setCoefL3(formulaire.getCoefL3());
		appel.setSeuilAnneePrecedente(formulaire.getSeuilAnneePrecedente());
		AppelDemo enregistre = appelRepository.save(appel);
		log.info("Appel publié {} « {} » sur {} ({}, domaine {}).", enregistre.getId(), enregistre.getTitre(),
				enregistre.getSite().getNom(), enregistre.getVille(), enregistre.getDomaine());
		evenements.publishEvent(new AppelDemoPublieEvent(enregistre.getSite()));
		return AppelVue.depuis(enregistre, LocalDate.now());
	}

	/**
	 * Enregistre une candidature reçue par le formulaire de [site] et renvoie son numéro de dossier.
	 * L'appel doit appartenir à ce site et être encore ouvert (sinon RegleMetierException).
	 */
	@Transactional
	public String recevoirCandidature(SiteDemo site, Long appelId, Map<String, Object> donnees) {
		AppelDemo appel = appelRepository.findById(appelId)
				.filter(trouve -> trouve.getSite() == site)
				.orElseThrow(() -> new RegleMetierException("Cet appel n'existe pas sur " + site.getNom() + "."));
		if (!appel.estOuvert(LocalDate.now())) {
			throw new RegleMetierException("La date limite de cet appel est dépassée.");
		}
		String numero = nouveauNumero(site);
		candidatureRepository.save(new CandidatureDemo(site, appel, numero, donnees));
		return numero;
	}

	@Transactional(readOnly = true)
	public CandidatureVue confirmation(SiteDemo site, String numero) {
		return candidatureRepository.findBySiteAndNumero(site, numero)
				.map(CandidatureVue::depuis)
				.orElseThrow(() -> new RessourceIntrouvableException("Aucune candidature n° " + numero + "."));
	}

	/**
	 * Domaines déjà connus (appels du faux site et offres de Postuli), sans doublon d'écriture, triés : proposés dans
	 * le champ « Domaine » de /demo/admin, qui accepte aussi un domaine nouveau.
	 */
	@Transactional(readOnly = true)
	public List<String> domainesConnus() {
		List<String> tous = new ArrayList<>(appelRepository.domainesConnus());
		tous.addAll(offreRepository.domainesConnus());
		Map<String, String> parCle = new LinkedHashMap<>();
		tous.stream().map(Libelles::propre).filter(d -> d != null).forEach(d -> parCle.putIfAbsent(Libelles.cle(d), d));
		return parCle.values().stream().sorted(Comparator.comparing(Libelles::cle)).toList();
	}

	/**
	 * Décision de l'établissement sur une candidature reçue (correctif 06), puis DecisionDemoEvent : le surveillant
	 * lit tout de suite la page Résultats du site. Une décision peut être changée (la dernière compte).
	 */
	@Transactional
	public void decider(String numero, DecisionDemo decision) {
		CandidatureDemo candidature = candidatureRepository.findByNumero(numero)
				.orElseThrow(() -> new RessourceIntrouvableException("Aucune candidature n° " + numero + "."));
		candidature.setDecision(decision);
		candidature.setDecideLe(Instant.now());
		candidatureRepository.save(candidature);
		log.info("Décision enregistrée : {} → {}.", numero, decision.getLibelle());
		evenements.publishEvent(new DecisionDemoEvent(candidature.getSite()));
	}

	/** Page publique Résultats d'un site : les candidatures décidées. */
	@Transactional(readOnly = true)
	public List<ResultatVue> resultats(SiteDemo site) {
		return candidatureRepository.findBySiteAndDecisionIsNotNullOrderByDecideLeDesc(site).stream()
				.map(ResultatVue::depuis)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<CandidatureVue> dernieresCandidatures() {
		return candidatureRepository.findTop20ByOrderByRecueLeDesc().stream().map(CandidatureVue::depuis).toList();
	}

	/** Numéro court et lisible, ex. « ISETA-7KQ2ZD » (sans 0/O ni 1/I, faciles à confondre). */
	private String nouveauNumero(SiteDemo site) {
		String prefixe = site.name().replace("_", "") + "-";
		String numero;
		do {
			StringBuilder suite = new StringBuilder(prefixe);
			for (int i = 0; i < LONGUEUR_NUMERO; i++) {
				suite.append(ALPHABET.charAt(aleatoire.nextInt(ALPHABET.length())));
			}
			numero = suite.toString();
		} while (candidatureRepository.existsByNumero(numero));
		return numero;
	}
}
