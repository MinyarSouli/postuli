package com.postuli.backend.surveillance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.demosite.AdressesFauxSite;
import com.postuli.backend.demosite.SiteDemo;
import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.notification.OffreOuverteEvent;
import com.postuli.backend.offre.CibleCondition;
import com.postuli.backend.offre.ConditionOffre;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.PieceRequise;
import com.postuli.backend.offre.SourceOffre;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeCondition;
import com.postuli.backend.offre.TypeOffre;
import com.postuli.backend.surveillance.dto.ScanResultDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleDto;
import com.postuli.backend.surveillance.dto.SiteSurveilleRequestDto;
import java.time.LocalDate;
import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/**
 * Le surveillant sur H2 avec des pages enregistrées (FICTIVES) : premier passage, page inchangée, nouvel appel,
 * offre déjà connue, sites surveillés ; et depuis le correctif 03, publication automatique : faux site → OUVERTE
 * avec les conditions lues, autre site → OUVERTE seulement si les informations obligatoires ont été lues.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({SurveillanceService.class, ScraperService.class, AdressesFauxSite.class})
@RecordApplicationEvents
class SurveillanceServiceTest {

	private static final String ADRESSE = "http://localhost:8080/demo/iset-a/appels";
	private static final String ADRESSE_B = "http://localhost:8080/demo/iset-b/appels";
	private static final String ADRESSE_REELLE = "https://etablissement-exemple.invalid/appels";

	@Autowired
	private SurveillanceService service;

	@Autowired
	private SiteSurveilleRepository siteRepository;

	@Autowired
	private EtablissementRepository etablissementRepository;

	@Autowired
	private OffreRepository offreRepository;

	@Autowired
	private ApplicationEvents evenements;

	private Etablissement etablissement;
	private SiteSurveille site;

	@BeforeEach
	void preparer() {
		etablissement = etablissementRepository.save(new Etablissement("ISET Démo A (fictif)", "Nabeul", null));
		site = nouveauSite(ADRESSE);
	}

	private SiteSurveille nouveauSite(String adresse) {
		SiteSurveilleDto dto = service.ajouterSite(new SiteSurveilleRequestDto(
				etablissement.getId(), adresse, List.of("mastère", "cycle ingénieur"), null));
		return siteRepository.findById(dto.id()).orElseThrow();
	}

	@Test
	void fauxSite_premierPassage_chaqueAppelEstPublieToutDeSuite_etNotifie() throws Exception {
		ScanResultDto resultat = service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE));

		assertThat(resultat.changementDetecte()).isTrue();
		assertThat(resultat.offresCreees()).hasSize(2).allSatisfy(o -> assertThat(o.statut()).isEqualTo("OUVERTE"));
		Offre offre = offreRepository.findById(resultat.offresCreees().get(0).id()).orElseThrow();
		assertThat(offre.getSource()).isEqualTo(SourceOffre.SURVEILLANT);
		assertThat(offre.getDomaine()).isEqualTo("informatique");
		assertThat(offre.getDateLimite()).isEqualTo(LocalDate.of(2099, 12, 29));
		assertThat(offre.getLienOfficiel()).isEqualTo("http://localhost:8080/demo/iset-a/candidature?appel=1");
		assertThat(evenements.stream(OffreOuverteEvent.class)).hasSize(2);
		assertThat(site.getDernierHash()).isNotNull();
		assertThat(site.getDernierScan()).isNotNull();
	}

	@Test
	void fauxSite_conditionsPiecesFormuleEtSeuilLusSurLaPage() throws Exception {
		SiteSurveille siteB = nouveauSite(ADRESSE_B);

		ScanResultDto resultat = service.analyser(siteB, ScraperServiceTest.page("demo-iset-b-conditions.html", ADRESSE_B));

		Offre offre = offreRepository.findById(resultat.offresCreees().get(0).id()).orElseThrow();
		assertThat(offre.getStatut()).isEqualTo(StatutOffre.OUVERTE);
		assertThat(offre.getType()).isEqualTo(TypeOffre.MASTERE_PRO);
		assertThat(offre.getDateOuverture()).isEqualTo(LocalDate.of(2026, 12, 1));
		assertThat(offre.getDateLimite()).isEqualTo(LocalDate.of(2099, 6, 30));
		assertThat(offre.getLienOfficiel()).isEqualTo("http://localhost:8080/demo/iset-b/candidature?formation=7");
		// La condition au type inconnu est ignorée, pas inventée
		assertThat(offre.getConditions()).extracting(ConditionOffre::getType, ConditionOffre::getValeur, ConditionOffre::getCible)
				.containsExactly(
						tuple(TypeCondition.LICENCE_ACCEPTEE, "Licence technologie informatique", null),
						tuple(TypeCondition.LICENCE_ACCEPTEE, "Licence en sciences de l'informatique", null),
						tuple(TypeCondition.MOYENNE_MIN, "10", CibleCondition.MOY_GENERALE),
						tuple(TypeCondition.REDOUBLEMENTS_MAX, "1", null));
		assertThat(offre.getPiecesRequises()).extracting(PieceRequise::getTypeDocument)
				.containsExactly(TypeDocument.CIN, TypeDocument.RELEVE_L3, TypeDocument.CV);
		assertThat(offre.getFormuleScore()).containsEntry("moy_l1", 1.0).containsEntry("moy_l3", 2.0).containsEntry("diviseur", 4.0);
		assertThat(offre.getSeuilAnneePrecedente()).isEqualTo(12.0);
		// Correctif 06 : ville de l'offre lue sur la page
		assertThat(offre.getVille()).isEqualTo("Sfax");
		assertThat(offre.villeEffective()).isEqualTo("Sfax");

		// Appel publié avant le correctif 03 : publié aussi (faux site), sans conditions ni formule
		Offre ancien = offreRepository.findById(resultat.offresCreees().get(1).id()).orElseThrow();
		assertThat(ancien.getStatut()).isEqualTo(StatutOffre.OUVERTE);
		assertThat(ancien.getType()).isEqualTo(TypeOffre.INGENIEUR);
		assertThat(ancien.getConditions()).isEmpty();
		assertThat(ancien.getFormuleScore()).isEmpty();
		// « INFORMATIQUE » ramené à l'écriture connue ; Nabeul = ville de l'établissement, donc pas gardée
		assertThat(ancien.getDomaine()).isEqualTo("informatique");
		assertThat(ancien.getVille()).isNull();
		assertThat(ancien.villeEffective()).isEqualTo("Nabeul");
	}

	@Test
	void autreSite_sansLicenceLue_resteAValider_sansNotification() throws Exception {
		SiteSurveille reel = nouveauSite(ADRESSE_REELLE);

		ScanResultDto resultat = service.analyser(reel, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE_REELLE));

		assertThat(resultat.offresCreees()).hasSize(2).allSatisfy(o -> assertThat(o.statut()).isEqualTo("A_VALIDER"));
		assertThat(evenements.stream(OffreOuverteEvent.class)).isEmpty();
	}

	@Test
	void autreSite_dateLimiteDomaineEtLicenceLus_publie() throws Exception {
		SiteSurveille reel = nouveauSite(ADRESSE_REELLE);

		ScanResultDto resultat = service.analyser(reel, ScraperServiceTest.page("demo-iset-b-conditions.html", ADRESSE_REELLE));

		assertThat(resultat.offresCreees()).extracting(ScanResultDto.OffreDetecteeDto::statut)
				.containsExactly("OUVERTE", "A_VALIDER");
		assertThat(evenements.stream(OffreOuverteEvent.class)).hasSize(1);
	}

	@Test
	void publiable_jamaisSiLaDateLimiteEstDepassee() {
		Offre depassee = new Offre();
		depassee.setDomaine("informatique");
		depassee.setDateLimite(LocalDate.now().minusDays(1));
		depassee.addCondition(new ConditionOffre(TypeCondition.LICENCE_ACCEPTEE, "Licence de test", null));

		assertThat(SurveillanceService.publiable(depassee, true)).isFalse();
		assertThat(SurveillanceService.publiable(depassee, false)).isFalse();
		depassee.setDateLimite(LocalDate.now());
		assertThat(SurveillanceService.publiable(depassee, false)).isTrue();
		depassee.setDomaine(SurveillanceService.DOMAINE_A_PRECISER);
		assertThat(SurveillanceService.publiable(depassee, false)).isFalse();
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
	void vraiSite_offreDejaSaisieAlaMain_pasDeDoublonDeTitre() throws Exception {
		// Pour un vrai site, un appel est reconnu par son titre (le faux site, lui, par son lien : correctif 07)
		site = nouveauSite(ADRESSE_REELLE);
		Offre manuelle = new Offre();
		manuelle.setEtablissement(etablissement);
		manuelle.setTitre("MASTÈRE PROFESSIONNEL EN GÉNIE LOGICIEL (FICTIF)".toLowerCase());
		manuelle.setType(TypeOffre.MASTERE_PRO);
		manuelle.setDomaine("informatique");
		manuelle.setStatut(StatutOffre.OUVERTE);
		offreRepository.save(manuelle);

		ScanResultDto resultat = service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE_REELLE));

		assertThat(resultat.offresCreees()).extracting(ScanResultDto.OffreDetecteeDto::titre)
				.containsExactly("Mastère de recherche en données (fictif)");
	}

	/** Page du faux site avec une session par identifiant (même titre, liens différents). */
	private static Document pageUnAppel(String titre, int... ids) {
		StringBuilder html = new StringBuilder("<main>");
		for (int id : ids) {
			html.append("""
					<article class="appel" data-id="%d">
					  <h2 class="appel-titre">%s</h2>
					  <span class="appel-type">Mastère professionnel</span> <span class="appel-domaine">informatique</span>
					  <time class="appel-date-limite" datetime="2099-06-%02d">%02d/06/2099</time>
					  <a class="bouton" href="/demo/iset-a/candidature?appel=%d">Postuler</a>
					</article>""".formatted(id, titre, id, id, id));
		}
		return Jsoup.parse(html.append("</main>").toString(), ADRESSE);
	}

	@Test
	void fauxSite_memeTitreNouvelleSession_nouvelleOffre() {
		service.analyser(site, pageUnAppel("Mastère professionnel en Cloud Computing", 7));

		// La page montre maintenant les deux sessions (même titre, autre date, autre lien)
		ScanResultDto resultat = service.analyser(site, pageUnAppel("Mastère professionnel en Cloud Computing", 7, 10));

		assertThat(resultat.offresCreees()).singleElement().satisfies(o -> assertThat(o.statut()).isEqualTo("OUVERTE"));
		assertThat(offreRepository.findAll()).filteredOn(o -> o.getTitre().equals("Mastère professionnel en Cloud Computing"))
				.extracting(Offre::getLienOfficiel).containsExactlyInAnyOrder(
						"http://localhost:8080/demo/iset-a/candidature?appel=7", "http://localhost:8080/demo/iset-a/candidature?appel=10");
	}

	@Test
	void fauxSite_offreResteeAValiderPourLeMemeLien_publieeEtNotifiee() {
		Offre ancienne = new Offre();
		ancienne.setEtablissement(etablissement);
		ancienne.setTitre("Mastère professionnel en Cloud Computing");
		ancienne.setType(TypeOffre.MASTERE_PRO);
		ancienne.setDomaine("à préciser");
		ancienne.setLienOfficiel("http://localhost:8080/demo/iset-a/candidature?appel=7");
		ancienne.setStatut(StatutOffre.A_VALIDER);
		ancienne.setSource(SourceOffre.SURVEILLANT);
		Long id = offreRepository.save(ancienne).getId();

		ScanResultDto resultat = service.analyser(site, pageUnAppel("Mastère professionnel en Cloud Computing", 7));

		assertThat(resultat.offresCreees()).singleElement().satisfies(o -> assertThat(o.id()).isEqualTo(id));
		Offre publiee = offreRepository.findById(id).orElseThrow();
		assertThat(publiee.getStatut()).isEqualTo(StatutOffre.OUVERTE);
		assertThat(publiee.getDomaine()).isEqualTo("informatique");
		assertThat(publiee.getDateLimite()).isEqualTo(LocalDate.of(2099, 6, 7));
		assertThat(evenements.stream(OffreOuverteEvent.class)).hasSize(1);
		assertThat(offreRepository.count()).isEqualTo(1);
	}

	@Test
	void rattrapage_empreinteDuFauxSiteRemiseAZero_prochainScanRelitTout() throws Exception {
		service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE));
		assertThat(service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE)).changementDetecte()).isFalse();

		assertThat(service.relireSitesDemoAuProchainScan()).isEqualTo(1);

		ScanResultDto relu = service.analyser(site, ScraperServiceTest.page("demo-iset-a-v1.html", ADRESSE));
		assertThat(relu.changementDetecte()).isTrue();
		assertThat(relu.offresCreees()).isEmpty();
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
	void scanImmediat_seulementLesSitesDuFauxSiteConcerne() {
		SiteSurveille siteB = nouveauSite(ADRESSE_B);
		nouveauSite(ADRESSE_REELLE);

		assertThat(service.idsSitesDemo(SiteDemo.ISET_A)).containsExactly(site.getId());
		assertThat(service.idsSitesDemo(SiteDemo.ISET_B)).containsExactly(siteB.getId());
	}

	@Test
	void typeDevine_selonLeTexte() {
		assertThat(SurveillanceService.devinerType("Cycle INGÉNIEUR")).isEqualTo(TypeOffre.INGENIEUR);
		assertThat(SurveillanceService.devinerType("Mastère de recherche")).isEqualTo(TypeOffre.MASTERE_RECHERCHE);
		assertThat(SurveillanceService.devinerType("Mastère professionnel")).isEqualTo(TypeOffre.MASTERE_PRO);
	}
}
