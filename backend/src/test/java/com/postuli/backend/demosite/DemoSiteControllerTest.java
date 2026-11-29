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
