package com.postuli.backend.autofill;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.postuli.backend.common.EnvoiAutomatiqueException;
import com.postuli.backend.demosite.AppelDemo;
import com.postuli.backend.demosite.AppelDemoRepository;
import com.postuli.backend.demosite.CandidatureDemo;
import com.postuli.backend.demosite.CandidatureDemoRepository;
import com.postuli.backend.demosite.SiteDemo;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Envoi automatique RÉEL par HTTP (sans navigateur) : le serveur de test démarre sur un port libre, et
 * JsoupRemplisseur remplit et envoie le vrai formulaire d'ISET Démo B, comme pendant la démonstration.
 * Données FICTIVES, effacées après chaque test.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class JsoupRemplisseurTest {

	@Value("${local.server.port}")
	private int port;

	@Autowired private JsoupRemplisseur remplisseur;
	@Autowired private AppelDemoRepository appelRepository;
	@Autowired private CandidatureDemoRepository candidatureRepository;

	private AppelDemo appel;

	@BeforeEach
	void preparer() {
		appel = appelRepository.save(new AppelDemo(SiteDemo.ISET_B, "Appel du test HTTP (fictif)", "informatique",
				"Mastère professionnel", LocalDate.now().plusDays(10), null));
	}

	@AfterEach
	void nettoyer() {
		candidatureRepository.deleteAll();
		appelRepository.deleteAll();
	}

	private Map<String, String> valeurs() {
		Map<String, String> valeurs = new LinkedHashMap<>();
		valeurs.put("nomFamille", "Test");
		valeurs.put("prenomCandidat", "Fictive");
		valeurs.put("courriel", "http-test@example.com");
		valeurs.put("numCin", "00000000");
		valeurs.put("naissance", "2004-03-12");
		valeurs.put("tel", "00 000 000");
		valeurs.put("diplome", "Licence de test");
		valeurs.put("moy3", "14.5");
		return valeurs;
	}

	@Test
	void formulaireRempliEtEnvoye_numeroDeDossierLuSurLaConfirmation() {
		String url = "http://localhost:" + port + SiteDemo.ISET_B.lienCandidature(appel.getId());

		String numero = remplisseur.remplirEtEnvoyer(url, valeurs());

		assertThat(numero).startsWith("ISETB-");
		CandidatureDemo recue = candidatureRepository.findBySiteAndNumero(SiteDemo.ISET_B, numero).orElseThrow();
		assertThat(recue.getDonnees()).containsEntry("nomFamille", "Test").containsEntry("numCin", "00000000")
				.containsEntry("moy3", 14.5);
	}

	@Test
	void champObligatoireManquant_formulaireRefuse_aucuneCandidature() {
		String url = "http://localhost:" + port + SiteDemo.ISET_B.lienCandidature(appel.getId());
		Map<String, String> incompletes = valeurs();
		incompletes.remove("moy3");

		assertThatThrownBy(() -> remplisseur.remplirEtEnvoyer(url, incompletes))
				.isInstanceOf(EnvoiAutomatiqueException.class).hasMessageContaining("refusé");
		assertThat(candidatureRepository.count()).isZero();
	}
}
