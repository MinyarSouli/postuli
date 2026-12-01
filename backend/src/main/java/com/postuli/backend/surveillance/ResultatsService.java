package com.postuli.backend.surveillance;

import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.CandidatureRepository;
import com.postuli.backend.candidature.StatutCandidature;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.common.SiteInjoignableException;
import com.postuli.backend.notification.DecisionCandidatureEvent;
import java.io.IOException;
import java.time.Instant;
import java.util.EnumSet;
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
 * Résultats des candidatures (correctif 06) : le surveillant lit la page Résultats d'un établissement (faux site)
 * et met à jour les candidatures envoyées automatiquement, retrouvées par leur numéro de dossier :
 * ACCEPTEE, REFUSEE ou LISTE_ATTENTE (BF18), avec la date de la décision.
 * Garde-fous : le numéro doit appartenir à une candidature de CET établissement ; un statut final (ACCEPTEE,
 * REFUSEE) ou pas encore envoyé (A_ENVOYER) n'est jamais modifié ; rien n'est fait si le statut est déjà le bon.
 * Chaque changement publie DecisionCandidatureEvent (notification serveur) ; l'app notifie de son côté.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResultatsService {

	/** Décisions qu'une page Résultats peut donner. */
	static final Set<StatutCandidature> DECISIONS =
			EnumSet.of(StatutCandidature.ACCEPTEE, StatutCandidature.REFUSEE, StatutCandidature.LISTE_ATTENTE);

	/** Statuts qu'une décision peut remplacer : envoyée, en étude, ou déjà en liste d'attente. */
	static final Set<StatutCandidature> MODIFIABLES = EnumSet.of(StatutCandidature.ENVOYEE_CONFIRMEE,
			StatutCandidature.ENVOYEE_DECLAREE, StatutCandidature.EN_ETUDE, StatutCandidature.LISTE_ATTENTE);

	private final SiteSurveilleRepository siteRepository;
	private final CandidatureRepository candidatureRepository;
	private final ScraperService scraper;
	private final ApplicationEventPublisher evenements;

	/** Sites actifs qui publient une page Résultats, pour la tâche planifiée. */
	@Transactional(readOnly = true)
	public List<Long> idsSitesAvecResultats() {
		return siteRepository.findByActifTrueAndUrlResultatsIsNotNullOrderByIdAsc().stream().map(SiteSurveille::getId).toList();
	}

	/** Lit la page Résultats du site ; renvoie le nombre de candidatures mises à jour (0 si le site n'en a pas). */
	@Transactional
	public int scanner(Long siteId) {
		SiteSurveille site = siteRepository.findById(siteId)
				.orElseThrow(() -> new RessourceIntrouvableException("Aucun site surveillé avec l'identifiant " + siteId + "."));
		if (site.getUrlResultats() == null) {
			return 0;
		}
		Document page;
		try {
			page = scraper.lire(site.getUrlResultats());
		} catch (IOException e) {
			throw new SiteInjoignableException("Le site " + site.getUrlResultats() + " ne répond pas : " + e.getMessage(), e);
		}
		return analyser(site, page);
	}

	/** Applique les décisions de la page (testable sans réseau). */
	@Transactional
	public int analyser(SiteSurveille site, Document page) {
		int misesAJour = 0;
		for (ResultatLu resultat : scraper.lireResultats(page)) {
			Optional<StatutCandidature> decision = decision(resultat.decision());
			if (decision.isEmpty()) {
				continue;
			}
			Optional<Candidature> trouvee = candidatureRepository.findByNumeroDossier(resultat.numero())
					.filter(c -> c.getOffre().getEtablissement().getId().equals(site.getEtablissement().getId()));
			if (trouvee.isEmpty()) {
				log.info("Résultat ignoré : aucune candidature de Postuli avec le numéro {} ({}).", resultat.numero(),
						site.getEtablissement().getNom());
				continue;
			}
			Candidature candidature = trouvee.get();
			StatutCandidature actuel = candidature.getStatut();
			if (actuel == decision.get()) {
				continue;
			}
			if (!MODIFIABLES.contains(actuel)) {
				log.info("Résultat ignoré pour la candidature {} ({}) : statut {} non modifiable.", candidature.getId(),
						resultat.numero(), actuel);
				continue;
			}
			candidature.setStatut(decision.get());
			candidature.setDateDecision(resultat.decideLe() != null ? resultat.decideLe() : Instant.now());
			candidatureRepository.save(candidature);
			log.info("Résultat appliqué à la candidature {} ({}) : {}.", candidature.getId(), resultat.numero(),
					decision.get());
			evenements.publishEvent(new DecisionCandidatureEvent(candidature.getId()));
			misesAJour++;
		}
		if (misesAJour > 0) {
			log.info("Surveillant : {} décision(s) lue(s) sur {}.", misesAJour, site.getUrlResultats());
		}
		return misesAJour;
	}

	private static Optional<StatutCandidature> decision(String code) {
		try {
			StatutCandidature statut = StatutCandidature.valueOf(code);
			return DECISIONS.contains(statut) ? Optional.of(statut) : Optional.empty();
		} catch (IllegalArgumentException e) {
			return Optional.empty();
		}
	}
}
