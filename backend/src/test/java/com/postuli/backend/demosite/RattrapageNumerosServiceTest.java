package com.postuli.backend.demosite;

import static org.assertj.core.api.Assertions.assertThat;

import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.CandidatureRepository;
import com.postuli.backend.candidature.StatutCandidature;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Rattrapage des numéros de dossier (correctif 07) sur H2 : la candidature envoyée sans numéro retrouve celle reçue
 * par le faux site pour le même appel et le même email (la plus récente avant l'envoi). Données FICTIVES.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({RattrapageNumerosService.class, AdressesFauxSite.class})
class RattrapageNumerosServiceTest {

	@Autowired private RattrapageNumerosService service;
	@Autowired private CandidatureRepository candidatureRepository;
	@Autowired private CandidatureDemoRepository candidatureDemoRepository;
	@Autowired private AppelDemoRepository appelRepository;
	@Autowired private EtablissementRepository etablissementRepository;
	@Autowired private OffreRepository offreRepository;
	@Autowired private EtudiantRepository etudiantRepository;

	private AppelDemo appel;
	private Candidature candidature;
	private final Instant envoi = Instant.parse("2026-12-01T00:44:42Z");

	@BeforeEach
	void preparer() {
		appel = appelRepository.save(new AppelDemo(SiteDemo.ISET_B, "Mastère de test (fictif)", "informatique",
				"Mastère de recherche", LocalDate.now().plusDays(10), null));
		Etablissement isetB = etablissementRepository.save(new Etablissement("ISET Démo B (test)", "Tunis", null));
		Offre offre = new Offre();
		offre.setEtablissement(isetB);
		offre.setTitre("Mastère de test (fictif)");
		offre.setType(TypeOffre.MASTERE_RECHERCHE);
		offre.setDomaine("informatique");
		offre.setStatut(StatutOffre.OUVERTE);
		offre.setLienOfficiel("http://localhost:8080/demo/iset-b/candidature?formation=" + appel.getId());
		offre = offreRepository.save(offre);
		Etudiant etudiante = new Etudiant();
		etudiante.setNom("Test");
		etudiante.setPrenom("Fictive");
		etudiante.setEmail("rattrapage@example.com");
		etudiante.setPasswordHash("hash-de-test");
		etudiante = etudiantRepository.save(etudiante);
		candidature = new Candidature();
		candidature.setEtudiant(etudiante);
		candidature.setOffre(offre);
		candidature.setStatut(StatutCandidature.ENVOYEE_DECLAREE);
		candidature.setDateEnvoi(envoi);
		candidature = candidatureRepository.save(candidature);
	}

	private void recue(String numero, String courriel, Instant quand) {
		CandidatureDemo demo = new CandidatureDemo(SiteDemo.ISET_B, appel, numero, Map.of("courriel", courriel));
		demo.setRecueLe(quand);
		candidatureDemoRepository.save(demo);
	}

	@Test
	void memeAppelEtMemeEmail_laPlusRecenteAvantLEnvoi() {
		recue("ISETB-AAAAAA", "rattrapage@example.com", envoi.minusSeconds(600));
		recue("ISETB-BBBBBB", "RATTRAPAGE@example.com", envoi.minusSeconds(16));
		recue("ISETB-CCCCCC", "autre@example.com", envoi.minusSeconds(5));
		recue("ISETB-DDDDDD", "rattrapage@example.com", envoi.plusSeconds(3600));

		assertThat(service.rattraper()).isEqualTo(1);

		assertThat(candidatureRepository.findById(candidature.getId()).orElseThrow().getNumeroDossier()).isEqualTo("ISETB-BBBBBB");
	}

	@Test
	void numeroDejaRattache_ouAucuneCorrespondance_rienNeChange() {
		recue("ISETB-AAAAAA", "autre@example.com", envoi.minusSeconds(10));

		assertThat(service.rattraper()).isZero();
		assertThat(candidatureRepository.findById(candidature.getId()).orElseThrow().getNumeroDossier()).isNull();
	}

	@Test
	void appelDuLien_siteEtParametre() {
		assertThat(RattrapageNumerosService.appelDuLien("http://localhost:8080/demo/iset-b/candidature?formation=12"))
				.contains(new RattrapageNumerosService.AppelDuLien(SiteDemo.ISET_B, 12L));
		assertThat(RattrapageNumerosService.appelDuLien("http://localhost:8080/demo/iset-a/candidature?appel=3"))
				.contains(new RattrapageNumerosService.AppelDuLien(SiteDemo.ISET_A, 3L));
		assertThat(RattrapageNumerosService.appelDuLien("http://localhost:8080/demo/iset-a/candidature?formation=3")).isEmpty();
		assertThat(RattrapageNumerosService.appelDuLien("https://exemple.invalid/inscription")).isEmpty();
	}
}
