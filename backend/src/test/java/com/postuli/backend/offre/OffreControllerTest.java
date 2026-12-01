package com.postuli.backend.offre;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.offre.dto.EtablissementResumeDto;
import com.postuli.backend.offre.dto.OffreResumeDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Teste la couche web des offres (paramètres, JSON, erreurs) ; le service est simulé avec Mockito.
 * Filtres de sécurité désactivés : les règles d'accès sont testées dans SecurityIntegrationTest.
 */
@WebMvcTest(OffreController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class OffreControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OffreService offreService;

	@Test
	void liste_transmetLesFiltresEtRenvoieLeJson() throws Exception {
		OffreResumeDto offre = new OffreResumeDto(3L, "Mastère de test (fictif)", TypeOffre.MASTERE_PRO, "informatique",
				"Nabeul", new EtablissementResumeDto(1L, "Institut Test (fictif)", "Nabeul"), 30,
				LocalDate.of(2026, 6, 1), LocalDate.of(2026, 7, 15), StatutOffre.OUVERTE, null);
		when(offreService.listerOffres(any(), any(), any(), eq(true))).thenReturn(List.of(offre));

		mockMvc.perform(get("/api/v1/offres").param("type", "MASTERE_PRO").param("ville", "Nabeul").param("ouvertes", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(3))
				.andExpect(jsonPath("$[0].etablissement.ville").value("Nabeul"))
				.andExpect(jsonPath("$[0].dateLimite").value("2026-07-15"));
		verify(offreService).listerOffres(null, TypeOffre.MASTERE_PRO, "Nabeul", true);
	}

	@Test
	void typeInvalide_renvoie400() throws Exception {
		mockMvc.perform(get("/api/v1/offres").param("type", "LICENCE"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void offreIntrouvable_renvoie404AuFormatCommun() throws Exception {
		when(offreService.getOffre(42L)).thenThrow(new RessourceIntrouvableException("Aucune offre avec l'identifiant 42."));

		mockMvc.perform(get("/api/v1/offres/42"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("INTROUVABLE"))
				.andExpect(jsonPath("$.message").value("Aucune offre avec l'identifiant 42."));
	}
}
