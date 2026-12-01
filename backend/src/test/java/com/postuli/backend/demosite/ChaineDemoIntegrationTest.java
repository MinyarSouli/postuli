package com.postuli.backend.demosite;

import static org.assertj.core.api.Assertions.assertThat;

import com.postuli.backend.autofill.FieldMapping;
import com.postuli.backend.autofill.FieldMappingRepository;
import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.CandidatureRepository;
import com.postuli.backend.candidature.CandidatureService;
import com.postuli.backend.candidature.StatutCandidature;
import com.postuli.backend.candidature.VerdictJuge;
import com.postuli.backend.candidature.dto.CandidatureDto;
import com.postuli.backend.candidature.dto.CandidatureRequestDto;
import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.dossier.DossierRepository;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.surveillance.SiteSurveille;
import com.postuli.backend.surveillance.SiteSurveilleRepository;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Toute la chaîne du faux site, de bout en bout, sur un vrai serveur de test (correctif 07) : publication sur
 * /demo/admin (POST de formulaire, comme le navigateur) → scan immédiat en arrière-plan → offre OUVERTE avec sa ville
 * → « Postuler » (verdict ÉLIGIBLE) → envoi HTTP au formulaire, numéro de dossier → « Accepter » sur /demo/admin →
 * page Résultats lue tout de suite → candidature ACCEPTEE avec la date. Données FICTIVES, effacées après le test.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = {"postuli.surveillance.active=true", "postuli.surveillance.delai-initial=PT1H"})
@ActiveProfiles("test")
class ChaineDemoIntegrationTest {

	private static final String TITRE = "Mastère professionnel chaîne complète (test)";
	private static final List<String> CHAMPS_B = List.of(
			"nomFamille", "prenomCandidat", "courriel", "numCin", "naissance", "tel", "diplome", "moy1", "moy2", "moy3");
	private static final List<String> CHAMPS_DOSSIER = List.of(
			"nom", "prenom", "email", "cin", "dateNaissance", "telephone", "licence", "moyL1", "moyL2", "moyL3");

	@Value("${local.server.port}")
	private int port;

	@Autowired private EtablissementRepository etablissementRepository;
	@Autowired private SiteSurveilleRepository siteRepository;
	@Autowired private FieldMappingRepository mappingRepository;
	@Autowired private EtudiantRepository etudiantRepository;
	@Autowired private DossierRepository dossierRepository;
	@Autowired private OffreRepository offreRepository;
	@Autowired private CandidatureRepository candidatureRepository;
	@Autowired private CandidatureDemoRepository candidatureDemoRepository;
	@Autowired private AppelDemoRepository appelRepository;
	@Autowired private CandidatureService candidatureService;

	private final HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
	private Etablissement isetB;
	private SiteSurveille site;
	private Etudiant etudiante;

	@BeforeEach
	void preparer() {
		String base = "http://localhost:" + port + "/demo/iset-b/";
		isetB = etablissementRepository.save(new Etablissement("ISET Démo B (chaîne, test)", "Tunis", null));
		site = new SiteSurveille();
		site.setEtablissement(isetB);
		site.setUrl(base + "appels");
		site.getMotsCles().add("mastère");
		site.setActif(true);
		site.setUrlFormulaire(base + "candidature");
		site.setUrlResultats(base + "resultats");
		site = siteRepository.save(site);
		for (int i = 0; i < CHAMPS_B.size(); i++) {
			mappingRepository.save(new FieldMapping(site, CHAMPS_B.get(i), CHAMPS_DOSSIER.get(i)));
		}
		etudiante = new Etudiant();
		etudiante.setNom("Test");
		etudiante.setPrenom("Fictive");
		etudiante.setEmail("chaine@example.com");
		etudiante.setPasswordHash("hash-de-test");
		etudiante = etudiantRepository.save(etudiante);
		Dossier dossier = new Dossier();
		dossier.setEtudiant(etudiante);
		dossier.setCin("00000000");
		dossier.setDateNaissance(LocalDate.of(2004, 3, 12));
		dossier.setTelephone("00 000 000");
		dossier.setLicence("Licence technologie informatique");
		dossier.setMoyL1(12.0);
		dossier.setMoyL2(13.0);
		dossier.setMoyL3(14.0);
		dossier.getDomaines().add("informatique");
		dossierRepository.save(dossier);
	}

	@AfterEach
	void nettoyer() {
		candidatureRepository.deleteAll(candidatureRepository.findByEtudiantId(etudiante.getId()));
		candidatureDemoRepository.deleteAll();
		appelRepository.deleteAll(appelRepository.findAll().stream().filter(a -> a.getTitre().equals(TITRE)).toList());
		offreRepository.deleteAll(offreRepository.findAll().stream().filter(o -> o.getTitre().equals(TITRE)).toList());
		mappingRepository.deleteAll(mappingRepository.findBySiteIdOrderByIdAsc(site.getId()));
		siteRepository.delete(site);
		dossierRepository.findByEtudiantId(etudiante.getId()).ifPresent(dossierRepository::delete);
		etudiantRepository.delete(etudiante);
		etablissementRepository.delete(isetB);
	}

	@Test
	void publication_offreOuverte_postuler_decision_statutMisAJour() throws Exception {
		// 1. Publication sur /demo/admin, exactement comme le navigateur
		Map<String, String> appel = new LinkedHashMap<>();
		appel.put("site", "ISET_B");
		appel.put("titre", TITRE);
		appel.put("domaine", "Informatique");
		appel.put("typeFormation", "Mastère professionnel");
		appel.put("ville", "Sfax");
		appel.put("dateLimite", LocalDate.now().plusDays(20).toString());
		appel.put("licences", "Licence technologie informatique");
		appel.put("moyenneMin", "10");
		appel.put("cibleMoyenne", "MOY_GENERALE");
		appel.put("redoublementsMax", "1");
		appel.put("pieces", "CIN");
		appel.put("coefL1", "1");
		appel.put("coefL2", "1");
		appel.put("coefL3", "2");
		appel.put("seuilAnneePrecedente", "12");
		HttpResponse<String> publication = poster("/demo/admin/appels", appel);
		assertThat(publication.statusCode()).isEqualTo(302);

		// 2. Scan immédiat (en arrière-plan) : l'offre arrive OUVERTE, avec sa ville
		Offre offre = attendre(() -> offreRepository.findAll().stream()
				.filter(o -> o.getTitre().equals(TITRE) && o.getStatut() == StatutOffre.OUVERTE).findFirst());
		assertThat(offre.getVille()).isEqualTo("Sfax");
		assertThat(offre.getDomaine()).isEqualToIgnoringCase("informatique");

		// 3. Postuler, verdict ÉLIGIBLE : envoi HTTP au formulaire du faux site, numéro de dossier gardé
		CandidatureDto envoyee = candidatureService.postuler(etudiante.getId(),
				new CandidatureRequestDto(offre.getId(), 13.25, VerdictJuge.ELIGIBLE));
		assertThat(envoyee.statut()).isEqualTo(StatutCandidature.ENVOYEE_CONFIRMEE);
		assertThat(envoyee.numeroDossier()).startsWith("ISETB-");

		// 4. Décision sur /demo/admin (POST du bouton « Accepter »)
		HttpResponse<String> decision = poster("/demo/admin/candidatures/" + envoyee.numeroDossier() + "/decision",
				Map.of("decision", "ACCEPTEE"));
		assertThat(decision.statusCode()).isEqualTo(302);
		assertThat(decision.headers().firstValue("Location")).hasValueSatisfying(
				l -> assertThat(l).contains("decide=" + envoyee.numeroDossier()));

		// 5. Page Résultats lue tout de suite : la candidature passe à ACCEPTEE, avec la date
		Candidature acceptee = attendre(() -> candidatureRepository.findById(envoyee.id())
				.filter(c -> c.getStatut() == StatutCandidature.ACCEPTEE));
		assertThat(acceptee.getDateDecision()).isNotNull();
	}

	private HttpResponse<String> poster(String chemin, Map<String, String> champs) throws Exception {
		String corps = champs.entrySet().stream()
				.map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
				.collect(Collectors.joining("&"));
		HttpRequest requete = HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin))
				.header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
				.POST(HttpRequest.BodyPublishers.ofString(corps, StandardCharsets.UTF_8))
				.build();
		return http.send(requete, HttpResponse.BodyHandlers.ofString());
	}

	/** Attend jusqu'à 15 s que la condition soit vraie (les scans tournent en arrière-plan). */
	private static <T> T attendre(Supplier<Optional<T>> recherche) throws InterruptedException {
		long fin = System.nanoTime() + Duration.ofSeconds(15).toNanos();
		while (System.nanoTime() < fin) {
			Optional<T> trouve = recherche.get();
			if (trouve.isPresent()) {
				return trouve.get();
			}
			Thread.sleep(200);
		}
		throw new AssertionError("Délai dépassé : la chaîne ne s'est pas terminée en 15 s.");
	}
}
