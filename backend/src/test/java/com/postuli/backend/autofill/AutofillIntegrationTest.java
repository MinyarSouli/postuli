package com.postuli.backend.autofill;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.postuli.backend.autofill.dto.MappingDto;
import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.CandidatureRepository;
import com.postuli.backend.candidature.CandidatureService;
import com.postuli.backend.candidature.StatutCandidature;
import com.postuli.backend.candidature.VerdictJuge;
import com.postuli.backend.candidature.dto.CandidatureDto;
import com.postuli.backend.candidature.dto.CandidatureRequestDto;
import com.postuli.backend.common.EnvoiAutomatiqueException;
import com.postuli.backend.common.RegleMetierException;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.demosite.AppelDemo;
import com.postuli.backend.demosite.AppelDemoRepository;
import com.postuli.backend.demosite.CandidatureDemoRepository;
import com.postuli.backend.demosite.SiteDemo;
import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.dossier.DossierRepository;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.notification.EnvoiConfirmeEvent;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;
import com.postuli.backend.surveillance.SiteSurveille;
import com.postuli.backend.surveillance.SiteSurveilleRepository;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Remplissage et envoi automatique de bout en bout, sur les VRAIS formulaires du faux site (iset-a et iset-b) :
 * un faux remplisseur envoie les valeurs calculées par le serveur aux contrôleurs du faux site (MockMvc), comme
 * JsoupRemplisseur le fait par HTTP (testé à part, JsoupRemplisseurTest). Si un nom de champ du mapping était faux,
 * le formulaire refuserait l'envoi. Depuis le correctif 03 : « Postuler » envoie tout seul au faux site quand le
 * juge de l'app dit ELIGIBLE. Données FICTIVES, chaque test annulé à la fin (@Transactional).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@RecordApplicationEvents
class AutofillIntegrationTest {

	private static final String BASE = "http://localhost";

	/**
	 * Remplace le vrai remplisseur HTTP : poste les valeurs au formulaire du faux site (appel choisi grâce au paramètre de l'URL,
	 * comme le menu déjà sélectionné de la vraie page), puis lit le numéro dans l'adresse de confirmation.
	 */
	@TestConfiguration
	static class FauxNavigateur {
		@Bean
		@Primary
		RemplisseurFormulaire fauxRemplisseur(ObjectProvider<MockMvc> mockMvc) {
			return (url, valeurs) -> {
				URI adresse = URI.create(url);
				MockHttpServletRequestBuilder envoi = post(adresse.getPath());
				valeurs.forEach(envoi::param);
				String requete = adresse.getQuery() == null ? "" : adresse.getQuery();
				if (requete.startsWith("appel=")) envoi.param("appelId", requete.substring(6));
				if (requete.startsWith("formation=")) envoi.param("formationId", requete.substring(10));
				try {
					MvcResult resultat = mockMvc.getObject().perform(envoi).andReturn();
					String redirection = resultat.getResponse().getRedirectedUrl();
					if (redirection == null) {
						throw new EnvoiAutomatiqueException("Formulaire refusé : " + resultat.getResponse().getContentAsString(), null);
					}
					return redirection.substring(redirection.lastIndexOf('/') + 1);
				} catch (EnvoiAutomatiqueException e) {
					throw e;
				} catch (Exception e) {
					throw new EnvoiAutomatiqueException(e.getMessage(), e);
				}
			};
		}
	}

	@Autowired private AutofillService autofillService;
	@Autowired private AutoSubmitService autoSubmitService;
	@Autowired private ApplicationEvents evenements;
	@Autowired private EtablissementRepository etablissementRepository;
	@Autowired private SiteSurveilleRepository siteRepository;
	@Autowired private FieldMappingRepository mappingRepository;
	@Autowired private AppelDemoRepository appelRepository;
	@Autowired private CandidatureDemoRepository candidatureDemoRepository;
	@Autowired private OffreRepository offreRepository;
	@Autowired private EtudiantRepository etudiantRepository;
	@Autowired private DossierRepository dossierRepository;
	@Autowired private CandidatureRepository candidatureRepository;
	@Autowired private CandidatureService candidatureService;

	private Etudiant etudiante;
	private Etablissement isetA;
	private Etablissement isetB;
	private SiteSurveille siteA;

	@BeforeEach
	void preparer() {
		etudiante = etudiante("autofill@example.com");
		Dossier dossier = new Dossier();
		dossier.setEtudiant(etudiante);
		dossier.setCin("00000000");
		dossier.setDateNaissance(LocalDate.of(2004, 3, 12));
		dossier.setTelephone("00 000 000");
		dossier.setLicence("Licence de test");
		dossier.setMoyL1(12.0);
		dossier.setMoyL2(13.0);
		dossier.setMoyL3(14.0);
		dossierRepository.save(dossier);

		isetA = etablissementRepository.save(new Etablissement("ISET Démo A (test)", "Nabeul", null));
		isetB = etablissementRepository.save(new Etablissement("ISET Démo B (test)", "Tunis", null));
		siteA = site(isetA, BASE + "/demo/iset-a/candidature",
				List.of("nom", "prenom", "email", "cin", "dateNaissance", "telephone", "licence", "moyenneL1", "moyenneL2", "moyenneL3"));
		site(isetB, BASE + "/demo/iset-b/candidature",
				List.of("nomFamille", "prenomCandidat", "courriel", "numCin", "naissance", "tel", "diplome", "moy1", "moy2", "moy3"));
	}

	@Test
	void mappingOffre_lienOfficielAvecAppelPrechoisi_envoiAutomatiquePermisSurLeFauxSite() {
		AppelDemo appel = appel(SiteDemo.ISET_A);
		Offre offre = offre(isetA, BASE + "/demo/iset-a/candidature?appel=" + appel.getId());

		MappingDto mapping = autofillService.mappingOffre(offre.getId());

		assertThat(mapping.siteId()).isEqualTo(siteA.getId());
		assertThat(mapping.url()).endsWith("?appel=" + appel.getId());
		assertThat(mapping.envoiAutomatique()).isTrue();
		assertThat(mapping.champs()).hasSize(10).first()
				.satisfies(c -> assertThat(c).isEqualTo(new MappingDto.ChampDto("nom", "nom")));
	}

	@Test
	void envoiAutomatique_isetA_formulaireAccepte_statutConfirme_evenementPublie() {
		Candidature candidature = candidature(offre(isetA, BASE + "/demo/iset-a/candidature?appel=" + appel(SiteDemo.ISET_A).getId()));

		CandidatureDto envoyee = autoSubmitService.envoyer(etudiante.getId(), candidature.getId());

		assertThat(envoyee.statut()).isEqualTo(StatutCandidature.ENVOYEE_CONFIRMEE);
		assertThat(envoyee.dateEnvoi()).isNotNull();
		Map<String, Object> recu = candidatureDemoRepository.findTop20ByOrderByRecueLeDesc().get(0).getDonnees();
		assertThat(recu).containsEntry("nom", "Test").containsEntry("email", "autofill@example.com")
				.containsEntry("cin", "00000000").containsEntry("moyenneL3", 14.0);
		assertThat(evenements.stream(EnvoiConfirmeEvent.class)).hasSize(1);
	}

	@Test
	void envoiAutomatique_isetB_memesInformationsSousDautresNoms() {
		Candidature candidature = candidature(offre(isetB, BASE + "/demo/iset-b/candidature?formation=" + appel(SiteDemo.ISET_B).getId()));

		autoSubmitService.envoyer(etudiante.getId(), candidature.getId());

		Map<String, Object> recu = candidatureDemoRepository.findTop20ByOrderByRecueLeDesc().get(0).getDonnees();
		assertThat(recu).containsEntry("nomFamille", "Test").containsEntry("courriel", "autofill@example.com")
				.containsEntry("numCin", "00000000").containsEntry("naissance", "2004-03-12").containsEntry("moy3", 14.0);
	}

	@Test
	void postuler_fauxSiteEtJugeEligible_envoyeeToutDeSuite_confirmee() {
		Offre offre = offre(isetB, BASE + "/demo/iset-b/candidature?formation=" + appel(SiteDemo.ISET_B).getId());

		CandidatureDto creee = candidatureService.postuler(etudiante.getId(),
				new CandidatureRequestDto(offre.getId(), 13.5, VerdictJuge.ELIGIBLE));

		assertThat(creee.statut()).isEqualTo(StatutCandidature.ENVOYEE_CONFIRMEE);
		assertThat(creee.dateEnvoi()).isNotNull();
		assertThat(creee.scoreCalcule()).isEqualTo(13.5);
		// Correctif 06 : numéro de dossier gardé pour retrouver la décision sur la page Résultats
		assertThat(creee.numeroDossier()).startsWith("ISETB-");
		assertThat(candidatureDemoRepository.findTop20ByOrderByRecueLeDesc().get(0).getDonnees())
				.containsEntry("numCin", "00000000");
		assertThat(evenements.stream(EnvoiConfirmeEvent.class)).hasSize(1);
	}

	@Test
	void postuler_jugeNonEligible_resteAEnvoyer_rienNestEnvoye() {
		for (VerdictJuge verdict : List.of(VerdictJuge.PIECES_MANQUANTES, VerdictJuge.A_COMPLETER, VerdictJuge.NON_ELIGIBLE)) {
			Offre offre = offre(isetA, BASE + "/demo/iset-a/candidature?appel=" + appel(SiteDemo.ISET_A).getId());

			CandidatureDto creee = candidatureService.postuler(etudiante.getId(),
					new CandidatureRequestDto(offre.getId(), null, verdict));

			assertThat(creee.statut()).as(verdict.name()).isEqualTo(StatutCandidature.A_ENVOYER);
		}
		assertThat(candidatureDemoRepository.count()).isZero();
	}

	@Test
	void postuler_eligibleMaisFormulaireRefuse_candidatureGardeeAEnvoyer() {
		// L'appel n'existe pas sur le faux site : le formulaire refuse l'envoi
		Offre offre = offre(isetA, BASE + "/demo/iset-a/candidature?appel=999999");

		CandidatureDto creee = candidatureService.postuler(etudiante.getId(),
				new CandidatureRequestDto(offre.getId(), null, VerdictJuge.ELIGIBLE));

		assertThat(creee.statut()).isEqualTo(StatutCandidature.A_ENVOYER);
		assertThat(candidatureRepository.findById(creee.id())).isPresent();
		assertThat(evenements.stream(EnvoiConfirmeEvent.class)).isEmpty();
	}

	@Test
	void postuler_vraiSiteEtJugeEligible_resteAEnvoyer() {
		Etablissement reel = etablissementRepository.save(new Etablissement("Établissement réel (test)", "Sousse", null));
		site(reel, "https://inscription.etablissement-exemple.invalid/candidature", List.of("nom"));

		CandidatureDto creee = candidatureService.postuler(etudiante.getId(),
				new CandidatureRequestDto(offre(reel, null).getId(), null, VerdictJuge.ELIGIBLE));

		assertThat(creee.statut()).isEqualTo(StatutCandidature.A_ENVOYER);
	}

	@Test
	void vraiSite_envoiAutomatiqueRefuse_preRemplissageSeulement() {
		Etablissement reel = etablissementRepository.save(new Etablissement("Établissement réel (test)", "Sousse", null));
		site(reel, "https://inscription.etablissement-exemple.invalid/candidature", List.of("nom"));
		Candidature candidature = candidature(offre(reel, null));

		assertThat(autofillService.mappingOffre(candidature.getOffre().getId()).envoiAutomatique()).isFalse();
		assertThatThrownBy(() -> autoSubmitService.envoyer(etudiante.getId(), candidature.getId()))
				.isInstanceOf(RegleMetierException.class).hasMessageContaining("démonstration");
	}

	@Test
	void refus_dejaEnvoyee_autreEtudiante_formulaireInconnu() {
		Candidature candidature = candidature(offre(isetA, null));
		candidature.setStatut(StatutCandidature.ENVOYEE_DECLAREE);
		Etudiant autre = etudiante("autre-autofill@example.com");
		Etablissement sansFormulaire = etablissementRepository.save(new Etablissement("Sans formulaire (test)", "Sfax", null));

		assertThatThrownBy(() -> autoSubmitService.envoyer(etudiante.getId(), candidature.getId()))
				.isInstanceOf(RegleMetierException.class);
		assertThatThrownBy(() -> autoSubmitService.envoyer(autre.getId(), candidature.getId()))
				.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> autofillService.mappingOffre(offre(sansFormulaire, null).getId()))
				.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> autofillService.mappingSite(999_999L)).isInstanceOf(RessourceIntrouvableException.class);
	}

	@Test
	void estFauxSite_seulementLesHotesPermisEtLeCheminDemo() {
		assertThat(autofillService.estFauxSite("http://localhost:8080/demo/iset-a/candidature")).isTrue();
		assertThat(autofillService.estFauxSite("http://localhost:8080/api/v1/offres")).isFalse();
		assertThat(autofillService.estFauxSite("https://exemple.invalid/demo/iset-a/candidature")).isFalse();
		assertThat(autofillService.estFauxSite("pas une adresse")).isFalse();
	}

	private Etudiant etudiante(String email) {
		Etudiant e = new Etudiant();
		e.setNom("Test");
		e.setPrenom("Fictive");
		e.setEmail(email);
		e.setPasswordHash("hash-de-test");
		return etudiantRepository.save(e);
	}

	private SiteSurveille site(Etablissement etablissement, String urlFormulaire, List<String> champsSite) {
		List<String> champsDossier = List.of("nom", "prenom", "email", "cin", "dateNaissance", "telephone", "licence", "moyL1", "moyL2", "moyL3");
		SiteSurveille site = new SiteSurveille();
		site.setEtablissement(etablissement);
		site.setUrl(urlFormulaire);
		site.getMotsCles().add("mastère");
		site.setActif(false);
		site.setUrlFormulaire(urlFormulaire);
		siteRepository.save(site);
		for (int i = 0; i < champsSite.size(); i++) {
			mappingRepository.save(new FieldMapping(site, champsSite.get(i), champsDossier.get(i)));
		}
		return site;
	}

	private AppelDemo appel(SiteDemo site) {
		return appelRepository.save(new AppelDemo(site, "Appel du test (fictif)", "informatique", "Mastère",
				LocalDate.now().plusDays(10), null));
	}

	private Offre offre(Etablissement etablissement, String lienOfficiel) {
		Offre offre = new Offre();
		offre.setEtablissement(etablissement);
		offre.setTitre("Offre du test (fictive)");
		offre.setType(TypeOffre.MASTERE_PRO);
		offre.setDomaine("informatique");
		offre.setStatut(StatutOffre.OUVERTE);
		offre.setLienOfficiel(lienOfficiel);
		return offreRepository.save(offre);
	}

	private Candidature candidature(Offre offre) {
		Candidature candidature = new Candidature();
		candidature.setEtudiant(etudiante);
		candidature.setOffre(offre);
		return candidatureRepository.save(candidature);
	}
}
