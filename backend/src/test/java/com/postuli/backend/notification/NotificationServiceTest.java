package com.postuli.backend.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.CandidatureRepository;
import com.postuli.backend.candidature.StatutCandidature;
import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.dossier.DossierRepository;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Notifications (BF22, BF23) sur H2, avec un faux envoi qui retient les messages au lieu de les envoyer.
 * Étudiantes, téléphones et offres FICTIFS.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({NotificationService.class, DeviceService.class, NotificationServiceTest.FauxEnvoi.class})
class NotificationServiceTest {

	/** Remplace FCM pendant les tests : garde (jetons, message) de chaque envoi. */
	@TestConfiguration
	static class FauxEnvoi {
		static final List<List<String>> JETONS = new ArrayList<>();
		static final List<MessagePush> MESSAGES = new ArrayList<>();

		@Bean
		EnvoiPush envoiPush() {
			return (jetons, message) -> {
				JETONS.add(List.copyOf(jetons));
				MESSAGES.add(message);
				return jetons.size();
			};
		}
	}

	@Autowired
	private NotificationService service;

	@Autowired
	private DeviceService deviceService;

	@Autowired
	private DeviceTokenRepository deviceTokenRepository;

	@Autowired
	private EtudiantRepository etudiantRepository;

	@Autowired
	private DossierRepository dossierRepository;

	@Autowired
	private EtablissementRepository etablissementRepository;

	@Autowired
	private OffreRepository offreRepository;

	@Autowired
	private CandidatureRepository candidatureRepository;

	private Etudiant amira;
	private Etudiant sara;
	private Etudiant lina;
	private Etablissement nabeul;

	@BeforeEach
	void preparer() {
		FauxEnvoi.JETONS.clear();
		FauxEnvoi.MESSAGES.clear();
		amira = etudiante("amira-notif@example.com");
		sara = etudiante("sara-notif@example.com");
		lina = etudiante("lina-notif@example.com");
		// Amira : informatique à Nabeul ; Sara : seulement le cycle ingénieur ; Lina : aucune préférence
		dossier(amira, Set.of("Informatique"), Set.of(), Set.of("nabeul"));
		dossier(sara, Set.of(), Set.of(TypeOffre.INGENIEUR), Set.of());
		dossier(lina, Set.of(), Set.of(), Set.of());
		deviceService.enregistrer(amira.getId(), "jeton-amira");
		deviceService.enregistrer(sara.getId(), "jeton-sara");
		deviceService.enregistrer(lina.getId(), "jeton-lina");
		nabeul = etablissementRepository.save(new Etablissement("Institut Test (fictif)", "Nabeul", null));
	}

	@Test
	void nouvelleOffre_seulesLesPreferencesQuiCorrespondent() {
		Offre mastere = offre(TypeOffre.MASTERE_PRO, "informatique", StatutOffre.OUVERTE, null);

		int vises = service.notifierNouvelleOffre(mastere.getId());

		// Amira (domaine + ville) ; pas Sara (type différent) ; pas Lina (aucune préférence)
		assertThat(vises).isEqualTo(1);
		assertThat(FauxEnvoi.JETONS).containsExactly(List.of("jeton-amira"));
		assertThat(FauxEnvoi.MESSAGES.get(0).donnees())
				.containsEntry("type", MessagePush.NOUVELLE_OFFRE)
				.containsEntry("offreId", mastere.getId().toString());
	}

	@Test
	void nouvelleOffre_aValider_personneNestPrevenu() {
		Offre detectee = offre(TypeOffre.INGENIEUR, "informatique", StatutOffre.A_VALIDER, null);

		assertThat(service.notifierNouvelleOffre(detectee.getId())).isZero();
		assertThat(FauxEnvoi.MESSAGES).isEmpty();
	}

	@Test
	void rappels_jMoins3_etJMoins1_pourLesCandidaturesAEnvoyer() {
		LocalDate aujourdhui = LocalDate.of(2026, 11, 29);
		candidature(amira, offre(TypeOffre.MASTERE_PRO, "a", StatutOffre.OUVERTE, aujourdhui.plusDays(3)), StatutCandidature.A_ENVOYER);
		candidature(amira, offre(TypeOffre.MASTERE_PRO, "b", StatutOffre.OUVERTE, aujourdhui.plusDays(1)), StatutCandidature.A_ENVOYER);
		candidature(sara, offre(TypeOffre.MASTERE_PRO, "c", StatutOffre.OUVERTE, aujourdhui.plusDays(2)), StatutCandidature.A_ENVOYER);
		candidature(sara, offre(TypeOffre.MASTERE_PRO, "d", StatutOffre.OUVERTE, aujourdhui.plusDays(1)), StatutCandidature.ENVOYEE_DECLAREE);

		int rappels = service.envoyerRappels(aujourdhui);

		assertThat(rappels).isEqualTo(2);
		assertThat(FauxEnvoi.JETONS).containsOnly(List.of("jeton-amira"));
		assertThat(FauxEnvoi.MESSAGES).extracting(MessagePush::titre)
				.containsExactlyInAnyOrder("Date limite dans 3 jours", "Date limite demain");
	}

	@Test
	void envoiConfirme_prevenirLEtudianteSeulement() {
		Candidature confirmee = candidature(amira, offre(TypeOffre.MASTERE_PRO, "x", StatutOffre.OUVERTE, null),
				StatutCandidature.ENVOYEE_CONFIRMEE);
		Candidature aEnvoyer = candidature(sara, offre(TypeOffre.MASTERE_PRO, "y", StatutOffre.OUVERTE, null),
				StatutCandidature.A_ENVOYER);

		assertThat(service.notifierEnvoiConfirme(confirmee.getId())).isEqualTo(1);
		assertThat(service.notifierEnvoiConfirme(aEnvoyer.getId())).isZero();
		assertThat(FauxEnvoi.MESSAGES).singleElement()
				.satisfies(m -> assertThat(m.donnees()).containsEntry("type", MessagePush.ENVOI_CONFIRME));
	}

	@Test
	void jetonDejaConnu_passeALaNouvelleEtudiante_sansDoublon() {
		deviceService.enregistrer(sara.getId(), "jeton-amira");

		assertThat(deviceTokenRepository.findByToken("jeton-amira").orElseThrow().getEtudiant().getId()).isEqualTo(sara.getId());
		assertThat(deviceTokenRepository.count()).isEqualTo(3);
	}

	private Etudiant etudiante(String email) {
		Etudiant etudiante = new Etudiant();
		etudiante.setNom("Test");
		etudiante.setPrenom("Fictive");
		etudiante.setEmail(email);
		etudiante.setPasswordHash("hash-de-test");
		return etudiantRepository.save(etudiante);
	}

	private void dossier(Etudiant etudiante, Set<String> domaines, Set<TypeOffre> types, Set<String> villes) {
		Dossier dossier = new Dossier();
		dossier.setEtudiant(etudiante);
		dossier.getDomaines().addAll(domaines);
		dossier.getTypesSouhaites().addAll(types);
		dossier.getVilles().addAll(villes);
		dossierRepository.save(dossier);
	}

	private Offre offre(TypeOffre type, String domaine, StatutOffre statut, LocalDate dateLimite) {
		Offre offre = new Offre();
		offre.setEtablissement(nabeul);
		offre.setTitre("Offre " + domaine + " (fictive)");
		offre.setType(type);
		offre.setDomaine(domaine);
		offre.setStatut(statut);
		offre.setDateLimite(dateLimite);
		return offreRepository.save(offre);
	}

	private Candidature candidature(Etudiant etudiante, Offre offre, StatutCandidature statut) {
		Candidature candidature = new Candidature();
		candidature.setEtudiant(etudiante);
		candidature.setOffre(offre);
		candidature.setStatut(statut);
		return candidatureRepository.save(candidature);
	}
}
