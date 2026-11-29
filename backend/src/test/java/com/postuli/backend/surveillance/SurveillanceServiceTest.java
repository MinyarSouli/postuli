package com.postuli.backend.surveillance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.SourceOffre;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;
import com.postuli.backend.surveillance.dto.ScanResultDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleRequestDto;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Le surveillant sur H2 avec des pages enregistrées (FICTIVES) : premier passage, page inchangée, nouvel appel,
 * offre déjà connue, sites surveillés.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({SurveillanceService.class, ScraperService.class})
class SurveillanceServiceTest {

	private static final String ADRESSE = "http://localhost:8080/demo/iset-a/appels";

	@Autowired
	private SurveillanceService service;

	@Autowired
	private SiteSurveilleRepository siteRepository;

	@Autowired
	private EtablissementRepository etablissementRepository;

	@Autowired
	private OffreRepository offreRepository;

	private Etablissement etablissement;
	private SiteSurveille site;

	@BeforeEach
	void preparer() {
		etablissement = etablissementRepository.save(new Etablissement("ISET Démo A (fictif)", "Nabeul", null));
		SiteSurveilleDto dto = service.ajouterSite(new SiteSurveilleRequestDto(
				etablissement.getId(), ADRESSE, List.of("mastère", "cycle ingénieur"), null));
		site = siteRepository.findById(dto.id()).orElseThrow();
	}

	@Test
	void premierPassage_chaqueAppelDevientUneOffreAValiderDuSurveillant() throws Exception {
		ScanResultDto resultat = service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE));

		assertThat(resultat.changementDetecte()).isTrue();
		assertThat(resultat.offresCreees()).hasSize(2).allSatisfy(o -> assertThat(o.statut()).isEqualTo("A_VALIDER"));
		Offre offre = offreRepository.findById(resultat.offresCreees().get(0).id()).orElseThrow();
		assertThat(offre.getSource()).isEqualTo(SourceOffre.SURVEILLANT);
		assertThat(offre.getStatut()).isEqualTo(StatutOffre.A_VALIDER);
		assertThat(offre.getDomaine()).isEqualTo("informatique");
		assertThat(offre.getDateLimite()).isEqualTo(LocalDate.of(2026, 12, 29));
		assertThat(offre.getLienOfficiel()).isEqualTo("http://localhost:8080/demo/iset-a/candidature?appel=1");
		assertThat(site.getDernierHash()).isNotNull();
		assertThat(site.getDernierScan()).isNotNull();
	}

	@Test
	void pageInchangee_aucunChangementNiOffre() throws Exception {
		service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE));

		ScanResultDto second = service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE));

		assertThat(second.changementDetecte()).isFalse();
		assertThat(second.offresCreees()).isEmpty();
	}

	@Test
	void nouvelAppel_seulLeNouveauEstCree_avecSonTypeDevine() throws Exception {
		service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE));

		ScanResultDto resultat = service.analyser(site, ScraperServiceTest.page("demo-iset-a-v2.html", ADRESSE));

		assertThat(resultat.changementDetecte()).isTrue();
		assertThat(resultat.offresCreees()).singleElement()
				.satisfies(o -> assertThat(o.titre()).isEqualTo("Cycle ingénieur en systèmes embarqués (fictif)"));
		Offre offre = offreRepository.findById(resultat.offresCreees().get(0).id()).orElseThrow();
		assertThat(offre.getType()).isEqualTo(TypeOffre.INGENIEUR);
	}

	@Test
	void offreDejaSaisieAlaMain_pasDeDoublon() throws Exception {
		Offre manuelle = new Offre();
		manuelle.setEtablissement(etablissement);
		manuelle.setTitre("MASTÈRE PROFESSIONNEL EN GÉNIE LOGICIEL (FICTIF)".toLowerCase());
		manuelle.setType(TypeOffre.MASTERE_PRO);
		manuelle.setDomaine("informatique");
		manuelle.setStatut(StatutOffre.OUVERTE);
		offreRepository.save(manuelle);

		ScanResultDto resultat = service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE));

		assertThat(resultat.offresCreees()).extracting(ScanResultDto.OffreDetecteeDto::titre)
				.containsExactly("Mastère de recherche en données (fictif)");
	}

	@Test
	void sitesSurveilles_listeEtEtablissementInconnu() {
		assertThat(service.listerSites()).singleElement().satisfies(dto -> {
			assertThat(dto.url()).isEqualTo(ADRESSE);
			assertThat(dto.motsCles()).containsExactly("mastère", "cycle ingénieur");
			assertThat(dto.actif()).isTrue();
		});
		assertThatThrownBy(() -> service.ajouterSite(new SiteSurveilleRequestDto(9999L, ADRESSE, List.of("mastère"), true)))
				.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> service.scanner(9999L)).isInstanceOf(RessourceIntrouvableException.class);
	}

	@Test
	void typeDevine_selonLeTexte() {
		assertThat(SurveillanceService.devinerType("Cycle INGÉNIEUR")).isEqualTo(TypeOffre.INGENIEUR);
		assertThat(SurveillanceService.devinerType("Mastère de recherche")).isEqualTo(TypeOffre.MASTERE_RECHERCHE);
		assertThat(SurveillanceService.devinerType("Mastère professionnel")).isEqualTo(TypeOffre.MASTERE_PRO);
	}
}
