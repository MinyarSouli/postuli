package com.postuli.backend.surveillance;

import static org.assertj.core.api.Assertions.assertThat;

import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.CandidatureRepository;
import com.postuli.backend.candidature.StatutCandidature;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.notification.DecisionCandidatureEvent;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/**
 * Lecture de la page Résultats (correctif 06) sur H2 avec une page enregistrée (FICTIVE) : décision recopiée par
 * numéro de dossier, avec sa date ; garde-fous (autre établissement, statut final, pas encore envoyée, déjà à jour).
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({ResultatsService.class, ScraperService.class})
@RecordApplicationEvents
class ResultatsServiceTest {

	private static final String PAGE = "http://localhost:8080/demo/iset-b/resultats";

	@Autowired private ResultatsService service;
	@Autowired private SiteSurveilleRepository siteRepository;
	@Autowired private EtablissementRepository etablissementRepository;
	@Autowired private OffreRepository offreRepository;
	@Autowired private EtudiantRepository etudiantRepository;
	@Autowired private CandidatureRepository candidatureRepository;
	@Autowired private ApplicationEvents evenements;

	private Etablissement isetB;
	private SiteSurveille site;
	private Etudiant etudiante;
	private int compteur;

	@BeforeEach
	void preparer() {
		isetB = etablissementRepository.save(new Etablissement("ISET Démo B (test)", "Tunis", null));
		site = new SiteSurveille();
		site.setEtablissement(isetB);
		site.setUrl("http://localhost:8080/demo/iset-b/appels");
		site.getMotsCles().add("mastère");
		site.setActif(true);
		site.setUrlResultats(PAGE);
		site = siteRepository.save(site);
		etudiante = new Etudiant();
		etudiante.setNom("Test");
		etudiante.setPrenom("Fictive");
		etudiante.setEmail("resultats@example.com");
		etudiante.setPasswordHash("hash-de-test");
		etudiante = etudiantRepository.save(etudiante);
	}

	private Candidature candidature(Etablissement etablissement, String numero, StatutCandidature statut) {
		Offre offre = new Offre();
		offre.setEtablissement(etablissement);
		offre.setTitre("Mastère de test " + (++compteur) + " (fictif)");
		offre.setType(TypeOffre.MASTERE_PRO);
		offre.setDomaine("informatique");
		offre.setStatut(StatutOffre.OUVERTE);
		offre = offreRepository.save(offre);
		Candidature candidature = new Candidature();
		candidature.setEtudiant(etudiante);
		candidature.setOffre(offre);
		candidature.setStatut(statut);
		candidature.setNumeroDossier(numero);
		return candidatureRepository.save(candidature);
	}

	@Test
	void decisionsRecopieesAvecLeurDate_etNotifiees() throws Exception {
		Candidature acceptee = candidature(isetB, "ISETB-AAAAAA", StatutCandidature.ENVOYEE_CONFIRMEE);
		Candidature enAttente = candidature(isetB, "ISETB-BBBBBB", StatutCandidature.EN_ETUDE);

		int misesAJour = service.analyser(site, ScraperServiceTest.page("demo-resultats.html", PAGE));

		assertThat(misesAJour).isEqualTo(2);
		Candidature relue = candidatureRepository.findById(acceptee.getId()).orElseThrow();
		assertThat(relue.getStatut()).isEqualTo(StatutCandidature.ACCEPTEE);
		assertThat(relue.getDateDecision()).isEqualTo(Instant.parse("2026-12-02T09:15:00Z"));
		assertThat(candidatureRepository.findById(enAttente.getId()).orElseThrow().getStatut())
				.isEqualTo(StatutCandidature.LISTE_ATTENTE);
		assertThat(evenements.stream(DecisionCandidatureEvent.class)).hasSize(2);
	}

	@Test
	void relireLaMemePage_aucunNouveauChangement() throws Exception {
		candidature(isetB, "ISETB-AAAAAA", StatutCandidature.ENVOYEE_CONFIRMEE);
		service.analyser(site, ScraperServiceTest.page("demo-resultats.html", PAGE));

		assertThat(service.analyser(site, ScraperServiceTest.page("demo-resultats.html", PAGE))).isZero();
		assertThat(evenements.stream(DecisionCandidatureEvent.class)).hasSize(1);
	}

	@Test
	void gardeFous_autreEtablissement_statutFinal_pasEncoreEnvoyee() throws Exception {
		Etablissement autre = etablissementRepository.save(new Etablissement("Autre établissement (test)", "Sfax", null));
		Candidature autreEtablissement = candidature(autre, "ISETB-AAAAAA", StatutCandidature.ENVOYEE_CONFIRMEE);
		Candidature refusee = candidature(isetB, "ISETB-BBBBBB", StatutCandidature.REFUSEE);

		assertThat(service.analyser(site, ScraperServiceTest.page("demo-resultats.html", PAGE))).isZero();
		assertThat(candidatureRepository.findById(autreEtablissement.getId()).orElseThrow().getStatut())
				.isEqualTo(StatutCandidature.ENVOYEE_CONFIRMEE);
		assertThat(candidatureRepository.findById(refusee.getId()).orElseThrow().getStatut())
				.isEqualTo(StatutCandidature.REFUSEE);
	}

	@Test
	void candidaturePasEncoreEnvoyee_nonModifiee() throws Exception {
		Candidature aEnvoyer = candidature(isetB, "ISETB-AAAAAA", StatutCandidature.A_ENVOYER);

		service.analyser(site, ScraperServiceTest.page("demo-resultats.html", PAGE));

		assertThat(candidatureRepository.findById(aEnvoyer.getId()).orElseThrow().getStatut())
				.isEqualTo(StatutCandidature.A_ENVOYER);
	}

	@Test
	void siteSansPageResultats_rienALire() {
		site.setUrlResultats(null);
		siteRepository.save(site);

		assertThat(service.scanner(site.getId())).isZero();
	}
}
