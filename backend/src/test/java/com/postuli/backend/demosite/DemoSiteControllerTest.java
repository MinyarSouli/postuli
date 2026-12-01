package com.postuli.backend.demosite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pages du faux site, de bout en bout (sécurité comprise : /demo/** est public, sans jeton).
 * Chaque test est annulé à la fin (@Transactional) ; les appels et candidatures sont FICTIFS.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DemoSiteControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AppelDemoRepository appelRepository;

	@Test
	void pageDesAppels_publiqueEtStructureePourLeSurveillant() throws Exception {
		appelRepository.save(new AppelDemo(SiteDemo.ISET_A, "Mastère vu par le test (fictif)", "informatique",
				"Mastère professionnel", LocalDate.now().plusDays(3), null));

		mockMvc.perform(get("/demo/iset-a/appels"))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"appel\"")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Mastère vu par le test (fictif)")));
	}

	@Test
	void publicationAvecConditions_pageDesAppelsBLesEcritEnAttributsData() throws Exception {
		mockMvc.perform(post("/demo/admin/appels")
						.param("site", "ISET_B")
						.param("titre", "Mastère publié par le test (fictif)")
						.param("domaine", "informatique")
						.param("typeFormation", "Mastère professionnel")
						.param("dateLimite", LocalDate.now().plusDays(20).toString())
						.param("licences", "Licence de test A\nLicence de test B\n")
						.param("moyenneMin", "11.5")
						.param("cibleMoyenne", "MOY_L3")
						.param("redoublementsMax", "0")
						.param("pieces", "CIN", "CV")
						.param("coefL1", "1").param("coefL2", "1").param("coefL3", "2")
						.param("seuilAnneePrecedente", "12.25")
						.param("ville", "Sfax"))
				.andExpect(status().is3xxRedirection());

		String admin = mockMvc.perform(get("/demo/admin")).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		assertThat(admin).contains("name=\"licences\"").contains("name=\"coefL3\"").contains("name=\"pieces\"")
				.contains("Mastère publié par le test (fictif)");
		mockMvc.perform(get("/demo")).andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("/demo/iset-b/appels")));

		String page = mockMvc.perform(get("/demo/iset-b/appels")).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		assertThat(page).contains("Mastère publié par le test (fictif)")
				.contains("data-type=\"LICENCE_ACCEPTEE\" data-valeur=\"Licence de test B\"")
				.contains("data-type=\"MOYENNE_MIN\" data-valeur=\"11.5\" data-cible=\"MOY_L3\"")
				.contains("data-type=\"REDOUBLEMENTS_MAX\" data-valeur=\"0\"")
				.contains("data-piece=\"CIN\"").contains("data-piece=\"CV\"")
				.contains("data-l3=\"2\"").contains("data-diviseur=\"4\"")
				.contains("class=\"appel-seuil\" data-valeur=\"12.25\"")
				.contains("/demo/iset-b/candidature?formation=")
				.contains("<span class=\"appel-ville\">Sfax</span>");
	}

	@Test
	void villeHorsDeLaListe_refusee_etDomaineDejaConnuGardeSonEcriture() throws Exception {
		appelRepository.save(new AppelDemo(SiteDemo.ISET_A, "Appel déjà publié (fictif)", "génie civil",
				"Mastère professionnel", LocalDate.now().plusDays(5), null));

		String refus = mockMvc.perform(post("/demo/admin/appels").param("site", "ISET_A").param("titre", "Appel (fictif)")
						.param("domaine", "informatique").param("typeFormation", "Mastère").param("ville", "Paris")
						.param("dateLimite", LocalDate.now().plusDays(10).toString()).param("licences", "Licence de test"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		assertThat(refus).contains("Choisis un gouvernorat de la liste");

		mockMvc.perform(post("/demo/admin/appels").param("site", "ISET_A").param("titre", "Appel accepté (fictif)")
						.param("domaine", "  GENIE civil ").param("typeFormation", "Mastère").param("ville", "Kébili")
						.param("dateLimite", LocalDate.now().plusDays(10).toString()).param("licences", "Licence de test"))
				.andExpect(status().is3xxRedirection());
		assertThat(appelRepository.findAll()).filteredOn(a -> a.getTitre().equals("Appel accepté (fictif)"))
				.singleElement().satisfies(a -> {
					assertThat(a.getDomaine()).isEqualTo("génie civil");
					assertThat(a.getVille()).isEqualTo("Kébili");
				});
	}

	@Test
	void decisionSurAdmin_publieeSurLaPageResultatsDuSite() throws Exception {
		AppelDemo appel = appelRepository.save(new AppelDemo(SiteDemo.ISET_B, "Cycle de test (fictif)", "informatique",
				"Cycle ingénieur", LocalDate.now().plusDays(3), null));
		String numero = mockMvc.perform(post("/demo/iset-b/candidature").param("formationId", appel.getId().toString())
						.param("nomFamille", "Test").param("prenomCandidat", "Fictive").param("courriel", "test@example.com")
						.param("numCin", "00000000").param("naissance", "2004-03-12").param("tel", "00 000 000")
						.param("diplome", "Licence de test").param("moy3", "14"))
				.andReturn().getResponse().getRedirectedUrl().replaceAll(".*/", "");

		assertThat(mockMvc.perform(get("/demo/iset-b/resultats")).andReturn().getResponse().getContentAsString())
				.contains("Aucune décision publiée");

		mockMvc.perform(post("/demo/admin/candidatures/" + numero + "/decision").param("decision", "ACCEPTEE"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/demo/admin?decide*"));

		String resultats = mockMvc.perform(get("/demo/iset-b/resultats")).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		assertThat(resultats).contains("data-numero=\"" + numero + "\" data-decision=\"ACCEPTEE\"").contains("Acceptée");
		assertThat(mockMvc.perform(get("/demo/iset-a/resultats")).andReturn().getResponse().getContentAsString())
				.doesNotContain(numero);
		assertThat(mockMvc.perform(get("/demo/admin")).andReturn().getResponse().getContentAsString())
				.contains(">Accepter</button>").contains(">Refuser</button>").contains("Liste d&#39;attente")
				.contains("name=\"ville\"").contains("datalist");
	}

	@Test
	void formulaireB_envoiValide_redirigeVersLaConfirmationQuiReafficheLesChamps() throws Exception {
		AppelDemo appel = appelRepository.save(new AppelDemo(SiteDemo.ISET_B, "Cycle de test (fictif)", "informatique",
				"Cycle ingénieur", LocalDate.now().plusDays(3), null));

		MvcResult envoi = mockMvc.perform(post("/demo/iset-b/candidature")
						.param("formationId", appel.getId().toString())
						.param("nomFamille", "Test")
						.param("prenomCandidat", "Fictive")
						.param("courriel", "test@example.com")
						.param("numCin", "00000000")
						.param("naissance", "2004-03-12")
						.param("tel", "00 000 000")
						.param("diplome", "Licence de test")
						.param("moy3", "14"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/demo/iset-b/confirmation/ISETB-*"))
				.andReturn();

		mockMvc.perform(get(envoi.getResponse().getRedirectedUrl()))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("numero-dossier")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("nomFamille")));
	}

	@Test
	void formulaireA_champsManquants_resteSurLaPageAvecLesErreurs() throws Exception {
		MvcResult resultat = mockMvc.perform(post("/demo/iset-a/candidature").param("nom", "Test"))
				.andExpect(status().isOk())
				.andReturn();
		assertThat(resultat.getResponse().getContentAsString()).contains("Obligatoire");
	}

	@Test
	void confirmationInconnue_pageHtml404() throws Exception {
		mockMvc.perform(get("/demo/iset-a/confirmation/ISETA-INCONNU"))
				.andExpect(status().isNotFound())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Page introuvable")));
	}
}
