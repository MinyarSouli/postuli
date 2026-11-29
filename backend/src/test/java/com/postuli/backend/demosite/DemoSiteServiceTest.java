package com.postuli.backend.demosite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.postuli.backend.common.RegleMetierException;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.demosite.dto.CandidatureVue;
import com.postuli.backend.demosite.dto.FormulaireAppel;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Faux site ISET Démo (H2) : publication d'un appel, réception et confirmation. Données FICTIVES. */
@DataJpaTest
@ActiveProfiles("test")
@Import(DemoSiteService.class)
class DemoSiteServiceTest {

	@Autowired
	private DemoSiteService service;

	@Autowired
	private AppelDemoRepository appelRepository;

	private AppelDemo appel(SiteDemo site, LocalDate dateLimite) {
		return appelRepository.save(new AppelDemo(site, "Appel de test (fictif)", "informatique",
				"Mastère professionnel", dateLimite, null));
	}

	@Test
	void publierPuisLister_lAppelApparaitSurSonSiteSeulement() {
		FormulaireAppel formulaire = new FormulaireAppel();
		formulaire.setSite(SiteDemo.ISET_A);
		formulaire.setTitre("  Mastère publié en test (fictif)  ");
		formulaire.setDateLimite(LocalDate.now().plusDays(10));
		formulaire.setDescription("   ");

		service.publierAppel(formulaire);

		assertThat(service.listerAppels(SiteDemo.ISET_A))
				.singleElement()
				.satisfies(vue -> {
					assertThat(vue.getTitre()).isEqualTo("Mastère publié en test (fictif)");
					assertThat(vue.getDescription()).isNull();
					assertThat(vue.isOuvert()).isTrue();
				});
		assertThat(service.listerAppels(SiteDemo.ISET_B)).isEmpty();
	}

	@Test
	void recevoirCandidature_gardeLesNomsDeChampsDuFormulaireEtDonneUnNumero() {
		AppelDemo appel = appel(SiteDemo.ISET_B, LocalDate.now());
		Map<String, Object> donnees = new LinkedHashMap<>();
		donnees.put("nomFamille", "Test");
		donnees.put("courriel", "test@example.com");

		String numero = service.recevoirCandidature(SiteDemo.ISET_B, appel.getId(), donnees);
		CandidatureVue vue = service.confirmation(SiteDemo.ISET_B, numero);

		assertThat(numero).matches("ISETB-[A-Z2-9]{6}");
		assertThat(vue.getDonnees()).containsEntry("nomFamille", "Test").containsEntry("courriel", "test@example.com");
		assertThat(vue.getAppelTitre()).isEqualTo("Appel de test (fictif)");
		assertThat(service.dernieresCandidatures()).extracting(CandidatureVue::getNumero).contains(numero);
	}

	@Test
	void recevoirCandidature_refuseUnAppelDunAutreSiteOuClos() {
		AppelDemo appelB = appel(SiteDemo.ISET_B, LocalDate.now().plusDays(5));
		AppelDemo appelClos = appel(SiteDemo.ISET_A, LocalDate.now().minusDays(1));

		assertThatThrownBy(() -> service.recevoirCandidature(SiteDemo.ISET_A, appelB.getId(), Map.of()))
				.isInstanceOf(RegleMetierException.class);
		assertThatThrownBy(() -> service.recevoirCandidature(SiteDemo.ISET_A, appelClos.getId(), Map.of()))
				.isInstanceOf(RegleMetierException.class)
				.hasMessageContaining("dépassée");
	}

	@Test
	void confirmation_numeroInconnuOuAutreSite_introuvable() {
		AppelDemo appel = appel(SiteDemo.ISET_A, LocalDate.now().plusDays(5));
		String numero = service.recevoirCandidature(SiteDemo.ISET_A, appel.getId(), Map.of("nom", "Test"));

		assertThatThrownBy(() -> service.confirmation(SiteDemo.ISET_B, numero))
				.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> service.confirmation(SiteDemo.ISET_A, "ISETA-INCONNU"))
				.isInstanceOf(RessourceIntrouvableException.class);
	}
}
