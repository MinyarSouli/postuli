package com.postuli.backend.surveillance;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

/**
 * Lecture des pages avec Jsoup, sur des pages HTML enregistrées dans src/test/resources/surveillance/
 * (contenu FICTIF) : aucun accès réseau pendant les tests.
 */
class ScraperServiceTest {

	private final ScraperService scraper = new ScraperService("test", Duration.ofSeconds(1));

	static Document page(String fichier, String adresse) throws IOException {
		try (InputStream entree = ScraperServiceTest.class.getResourceAsStream("/surveillance/" + fichier)) {
			assertThat(entree).as(fichier).isNotNull();
			return Jsoup.parse(new String(entree.readAllBytes(), StandardCharsets.UTF_8), adresse);
		}
	}

	@Test
	void pageDuFauxSite_litTitreDateDomaineEtLienAbsolu() throws IOException {
		Document page = page("demo-iset-a-v1.html", "http://localhost:8080/demo/iset-a/appels");

		List<AppelDetecte> appels = scraper.detecter(page, List.of("mastère"));

		assertThat(appels).extracting(AppelDetecte::titre).containsExactly(
				"Mastère professionnel en génie logiciel (fictif)", "Mastère de recherche en données (fictif)");
		AppelDetecte premier = appels.get(0);
		assertThat(premier.dateLimite()).isEqualTo(LocalDate.of(2099, 12, 29));
		assertThat(premier.domaine()).isEqualTo("informatique");
		assertThat(premier.lien()).isEqualTo("http://localhost:8080/demo/iset-a/candidature?appel=1");
	}

	@Test
	void pageDuFauxSiteAvecConditions_litConditionsPiecesFormuleSeuilEtDates() throws IOException {
		Document page = page("demo-iset-b-conditions.html", "http://localhost:8080/demo/iset-b/appels");

		AppelDetecte appel = scraper.detecter(page, List.of("mastère")).get(0);

		assertThat(appel.typeTexte()).isEqualTo("Mastère professionnel");
		assertThat(appel.dateOuverture()).isEqualTo(LocalDate.of(2026, 12, 1));
		assertThat(appel.dateLimite()).isEqualTo(LocalDate.of(2099, 6, 30));
		assertThat(appel.lien()).isEqualTo("http://localhost:8080/demo/iset-b/candidature?formation=7");
		assertThat(appel.conditions()).hasSize(5).first()
				.isEqualTo(new AppelDetecte.ConditionLue("LICENCE_ACCEPTEE", "Licence technologie informatique", null));
		assertThat(appel.conditions().get(2))
				.isEqualTo(new AppelDetecte.ConditionLue("MOYENNE_MIN", "10", "MOY_GENERALE"));
		assertThat(appel.pieces()).containsExactly("CIN", "RELEVE_L3", "CV");
		assertThat(appel.formule()).containsExactly(Map.entry("moy_l1", 1.0), Map.entry("moy_l2", 1.0),
				Map.entry("moy_l3", 2.0), Map.entry("diviseur", 4.0));
		assertThat(appel.seuil()).isEqualTo(12.0);
	}

	@Test
	void villeEtPageResultats_lues() throws IOException {
		List<AppelDetecte> appels = scraper.detecter(
				page("demo-iset-b-conditions.html", "http://localhost:8080/demo/iset-b/appels"), List.of("mastère", "ingénieur"));
		assertThat(appels).extracting(AppelDetecte::ville).containsExactly("Sfax", "Nabeul");

		List<ResultatLu> resultats = scraper.lireResultats(page("demo-resultats.html", "http://localhost:8080/"));
		// La ligne sans numéro est ignorée ; la décision inconnue est lue telle quelle (ResultatsService l'écarte)
		assertThat(resultats).extracting(ResultatLu::numero).containsExactly("ISETB-AAAAAA", "ISETB-BBBBBB", "ISETB-CCCCCC");
		assertThat(resultats.get(0).decision()).isEqualTo("ACCEPTEE");
		assertThat(resultats.get(0).decideLe()).isEqualTo(java.time.Instant.parse("2026-12-02T09:15:00Z"));
	}

	@Test
	void pageStructuree_chaqueArticleEstUnAppel_sansFiltreDeMotsCles() throws IOException {
		// Correctif 07 : sur le faux site, « Cycle d'ingénieur » ne contient pas « cycle ingénieur » mais reste un appel
		Document page = Jsoup.parse("""
				<main>
				  <article class="appel" data-id="13"><h2 class="appel-titre">Cycle d'ingènieur en informatique</h2>
				    <span class="appel-type">Cycle d'ingénieur</span><a class="bouton" href="/demo/iset-a/candidature?appel=13">Postuler</a></article>
				  <article class="appel" data-id="14"><h2 class="appel-titre">Cycle d'ingènieur en informatique</h2>
				    <a class="bouton" href="/demo/iset-a/candidature?appel=14">Postuler</a></article>
				</main>""", "http://localhost:8080/demo/iset-a/appels");

		List<AppelDetecte> appels = scraper.detecter(page, List.of("mastère", "cycle ingénieur"));

		// Même titre, deux sessions (deux liens) : deux appels
		assertThat(appels).extracting(AppelDetecte::lien).containsExactly(
				"http://localhost:8080/demo/iset-a/candidature?appel=13", "http://localhost:8080/demo/iset-a/candidature?appel=14");
		assertThat(scraper.detecter(page("demo-iset-a-v2.html", "http://localhost:8080/"), List.of("doctorat"))).hasSize(3);
	}

	@Test
	void pageQuelconque_motsClesGardes_majusculesEtAccentsIgnores() throws IOException {
		Document page = page("page-universite-generique.html", "https://faculte-exemple.invalid/actualites");

		assertThat(scraper.detecter(page, List.of("MASTERE"))).hasSize(2);
		assertThat(scraper.detecter(page, List.of("doctorat"))).isEmpty();
	}

	@Test
	void pageGenerique_titresEtLiensAvecMotCle_sansDoublonNiMenu() throws IOException {
		Document page = page("page-universite-generique.html", "https://faculte-exemple.invalid/actualites");

		List<AppelDetecte> appels = scraper.detecter(page, List.of("appel à candidature", "mastère"));

		assertThat(appels).extracting(AppelDetecte::titre).containsExactly(
				"Appel à candidature – Mastère professionnel en réseaux (fictif) – date limite : 15/07/2026",
				"APPEL À CANDIDATURE : CYCLE INGÉNIEUR EN GÉNIE CIVIL (fictif)",
				"Mastère de recherche en mathématiques appliquées : ouverture des inscriptions (fictif)");
		assertThat(appels.get(0).dateLimite()).isEqualTo(LocalDate.of(2026, 7, 15));
		assertThat(appels.get(0).lien()).isEqualTo("https://faculte-exemple.invalid/docs/appel-mastere-pro-reseaux.pdf");
		assertThat(appels.get(2).lien()).isNull();
	}

	@Test
	void pageSansAppel_rienDetecte() throws IOException {
		assertThat(scraper.detecter(page("page-sans-appel.html", "https://exemple.invalid/"),
				List.of("appel à candidature", "mastère", "ingénieur"))).isEmpty();
	}

	@Test
	void empreinte_dependDuTexteEtPasDeLaMiseEnPage() throws IOException {
		Document v1 = page("demo-iset-a-v1.html", "http://localhost:8080/");
		Document v1Autrement = Jsoup.parse(v1.html().replace("class=\"bouton\"", "class=\"bouton grand\""));
		Document v2 = page("demo-iset-a-v2.html", "http://localhost:8080/");

		assertThat(scraper.empreinte(v1)).hasSize(64).isEqualTo(scraper.empreinte(v1Autrement));
		assertThat(scraper.empreinte(v1)).isNotEqualTo(scraper.empreinte(v2));
	}
}
