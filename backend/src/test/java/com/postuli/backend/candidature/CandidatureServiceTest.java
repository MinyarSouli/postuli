package com.postuli.backend.candidature;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.postuli.backend.autofill.AutoSubmitService;
import com.postuli.backend.candidature.dto.BatchRequestDto;
import com.postuli.backend.candidature.dto.BatchResultDto;
import com.postuli.backend.candidature.dto.CandidatureDto;
import com.postuli.backend.candidature.dto.CandidatureRequestDto;
import com.postuli.backend.candidature.dto.EchecDto;
import com.postuli.backend.candidature.mapper.CandidatureMapper;
import com.postuli.backend.common.ConflitException;
import com.postuli.backend.common.RegleMetierException;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.dossier.CompletudeService;
import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.dossier.DossierRepository;
import com.postuli.backend.dossier.DossierService;
import com.postuli.backend.dossier.mapper.DossierMapper;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeOffre;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Teste les règles des candidatures sur une base H2 : création avec snapshot, doublon, offre fermée ou
 * hors délais, candidature groupée et transitions de statut. Toutes les données sont fictives.
 * L'envoi automatique au faux site est remplacé par un faux (Mockito) : on vérifie seulement QUAND il est demandé.
 */
@DataJpaTest
@ActiveProfiles("test")
@ImportAutoConfiguration(JacksonAutoConfiguration.class)
@Import({CandidatureService.class, CandidatureMapper.class, DossierService.class, DossierMapper.class,
		CompletudeService.class})
class CandidatureServiceTest {

	@Autowired
	private CandidatureService candidatureService;

	@Autowired
	private CandidatureRepository candidatureRepository;

	@Autowired
	private OffreRepository offreRepository;

	@Autowired
	private EtablissementRepository etablissementRepository;

	@Autowired
	private EtudiantRepository etudiantRepository;

	@Autowired
	private DossierRepository dossierRepository;

	@Autowired
	private EntityManager entityManager;

	@MockitoBean
	private AutoSubmitService autoSubmitService;

	private final LocalDate aujourdhui = LocalDate.now();

	private Long amiraId;
	private Long saraId;
	private Offre ouverte;
	private Offre ouverteSansDateLimite;
	private Offre fermee;
	private Offre expiree;
	private Offre pasEncoreOuverte;
	private Offre aValider;

	@BeforeEach
	void preparer() {
		Etudiant amira = etudiantRepository.save(etudiante("amira-cand@example.com"));
		amiraId = amira.getId();
		saraId = etudiantRepository.save(etudiante("sara-cand@example.com")).getId();

		Dossier dossier = new Dossier();
		dossier.setEtudiant(amira);
		dossier.setCin("00000000");
		dossier.setMoyL3(14.0);
		dossier.getDomaines().add("informatique");
		dossierRepository.save(dossier);

		Etablissement etablissement = etablissementRepository.save(new Etablissement("Institut Test (fictif)", "Nabeul", null));
		ouverte = offre(etablissement, StatutOffre.OUVERTE, aujourdhui.minusDays(5), aujourdhui);
		ouverteSansDateLimite = offre(etablissement, StatutOffre.OUVERTE, null, null);
		fermee = offre(etablissement, StatutOffre.FERMEE, null, aujourdhui.plusDays(10));
		expiree = offre(etablissement, StatutOffre.OUVERTE, null, aujourdhui.minusDays(1));
		pasEncoreOuverte = offre(etablissement, StatutOffre.OUVERTE, aujourdhui.plusDays(1), aujourdhui.plusDays(20));
		aValider = offre(etablissement, StatutOffre.A_VALIDER, null, aujourdhui.plusDays(20));
		offreRepository.saveAll(List.of(ouverte, ouverteSansDateLimite, fermee, expiree, pasEncoreOuverte, aValider));
		entityManager.flush();
		entityManager.clear();
	}

	@Test
	void postuler_creeAEnvoyer_avecLeScoreEtLaCopieDuDossier() {
		CandidatureDto candidature = candidatureService.postuler(amiraId, new CandidatureRequestDto(ouverte.getId(), 13.6));

		assertThat(candidature.statut()).isEqualTo(StatutCandidature.A_ENVOYER);
		assertThat(candidature.scoreCalcule()).isEqualTo(13.6);
		assertThat(candidature.dateEnvoi()).isNull();
		assertThat(candidature.offre().etablissement()).isEqualTo("Institut Test (fictif)");

		Map<String, Object> snapshot = candidatureRepository.findById(candidature.id()).orElseThrow().getDossierSnapshot();
		assertThat(snapshot).containsEntry("cin", "00000000").containsEntry("moyL3", 14.0)
				.containsEntry("domaines", List.of("informatique"))
				.containsKey("completude");
	}

	@Test
	void postuler_envoiAutomatiqueDemandeSeulementSiLeJugeDitEligible() {
		CandidatureDto piecesManquantes = candidatureService.postuler(amiraId,
				new CandidatureRequestDto(ouverteSansDateLimite.getId(), 13.6, VerdictJuge.PIECES_MANQUANTES));
		assertThat(piecesManquantes.statut()).isEqualTo(StatutCandidature.A_ENVOYER);
		verify(autoSubmitService, never()).envoyerSiFauxSite(any());

		candidatureService.postuler(amiraId, new CandidatureRequestDto(ouverte.getId(), 14.0, VerdictJuge.ELIGIBLE));
		verify(autoSubmitService).envoyerSiFauxSite(any());
	}

	@Test
	void envoiDeclare_avecLeNumeroLuParLApp_numeroGarde() {
		CandidatureDto creee = candidatureService.postuler(amiraId, new CandidatureRequestDto(ouverte.getId(), null));

		CandidatureDto declaree = candidatureService.changerStatut(amiraId, creee.id(), StatutCandidature.ENVOYEE_DECLAREE,
				" ISETA-7KQ2ZD ");

		assertThat(declaree.statut()).isEqualTo(StatutCandidature.ENVOYEE_DECLAREE);
		assertThat(declaree.numeroDossier()).isEqualTo("ISETA-7KQ2ZD");
	}

	@Test
	void postuler_refuseDoublonOffresInvisiblesFermeesOuHorsDelais() {
		candidatureService.postuler(amiraId, new CandidatureRequestDto(ouverte.getId(), null));

		assertThatThrownBy(() -> candidatureService.postuler(amiraId, new CandidatureRequestDto(ouverte.getId(), null)))
				.isInstanceOf(ConflitException.class);
		assertThatThrownBy(() -> candidatureService.postuler(amiraId, new CandidatureRequestDto(aValider.getId(), null)))
				.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> candidatureService.postuler(amiraId, new CandidatureRequestDto(999_999L, null)))
				.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> candidatureService.postuler(amiraId, new CandidatureRequestDto(fermee.getId(), null)))
				.isInstanceOf(RegleMetierException.class).hasMessageContaining("fermée");
		assertThatThrownBy(() -> candidatureService.postuler(amiraId, new CandidatureRequestDto(expiree.getId(), null)))
				.isInstanceOf(RegleMetierException.class).hasMessageContaining("dépassée");
		assertThatThrownBy(() -> candidatureService.postuler(amiraId, new CandidatureRequestDto(pasEncoreOuverte.getId(), null)))
				.isInstanceOf(RegleMetierException.class).hasMessageContaining("ouvrent");
	}

	@Test
	void postuler_sansDossierEnregistre_estRefuse() {
		assertThatThrownBy(() -> candidatureService.postuler(saraId, new CandidatureRequestDto(ouverte.getId(), null)))
				.isInstanceOf(RegleMetierException.class)
				.hasMessageContaining("dossier");
	}

	@Test
	void batch_unEchecNAnnulePasLesAutres() {
		BatchResultDto resultat = candidatureService.postulerPlusieurs(amiraId, new BatchRequestDto(List.of(
				new CandidatureRequestDto(ouverte.getId(), 13.0),
				new CandidatureRequestDto(fermee.getId(), 12.0),
				new CandidatureRequestDto(ouverteSansDateLimite.getId(), 11.0),
				new CandidatureRequestDto(ouverte.getId(), 13.0))));

		assertThat(resultat.creees()).extracting(c -> c.offre().id())
				.containsExactly(ouverte.getId(), ouverteSansDateLimite.getId());
		assertThat(resultat.echecs()).extracting(EchecDto::offreId, EchecDto::code)
				.containsExactly(
						tuple(fermee.getId(), "REGLE_METIER"),
						tuple(ouverte.getId(), "CONFLIT"));
		// Triées par date limite : celle d'aujourd'hui d'abord, celle sans date limite à la fin
		assertThat(candidatureService.listerCandidatures(amiraId)).extracting(c -> c.offre().id())
				.containsExactly(ouverte.getId(), ouverteSansDateLimite.getId());
	}

	@Test
	void statut_transitionsAutoriseesEtInterdites() {
		Long id = candidatureService.postuler(amiraId, new CandidatureRequestDto(ouverte.getId(), null)).id();

		// Jamais ENVOYEE_CONFIRMEE par l'étudiante, et pas de saut direct vers ACCEPTEE
		assertThatThrownBy(() -> candidatureService.changerStatut(amiraId, id, StatutCandidature.ENVOYEE_CONFIRMEE))
				.isInstanceOf(RegleMetierException.class);
		assertThatThrownBy(() -> candidatureService.changerStatut(amiraId, id, StatutCandidature.ACCEPTEE))
				.isInstanceOf(RegleMetierException.class);

		CandidatureDto declaree = candidatureService.changerStatut(amiraId, id, StatutCandidature.ENVOYEE_DECLAREE);
		assertThat(declaree.statut()).isEqualTo(StatutCandidature.ENVOYEE_DECLAREE);
		assertThat(declaree.dateEnvoi()).isNotNull();

		assertThat(candidatureService.changerStatut(amiraId, id, StatutCandidature.EN_ETUDE).statut())
				.isEqualTo(StatutCandidature.EN_ETUDE);
		assertThat(candidatureService.changerStatut(amiraId, id, StatutCandidature.REFUSEE).statut())
				.isEqualTo(StatutCandidature.REFUSEE);
		// REFUSEE est final
		assertThatThrownBy(() -> candidatureService.changerStatut(amiraId, id, StatutCandidature.EN_ETUDE))
				.isInstanceOf(RegleMetierException.class);
	}

	@Test
	void statut_candidatureDUneAutreEtudiante_introuvable() {
		Long id = candidatureService.postuler(amiraId, new CandidatureRequestDto(ouverte.getId(), null)).id();

		assertThatThrownBy(() -> candidatureService.changerStatut(saraId, id, StatutCandidature.ENVOYEE_DECLAREE))
				.isInstanceOf(RessourceIntrouvableException.class);
		assertThat(candidatureService.listerCandidatures(saraId)).isEmpty();
	}

	private static Offre offre(Etablissement etablissement, StatutOffre statut, LocalDate ouverture, LocalDate limite) {
		Offre offre = new Offre();
		offre.setEtablissement(etablissement);
		offre.setTitre("Offre de test (fictive)");
		offre.setType(TypeOffre.MASTERE_PRO);
		offre.setDomaine("informatique");
		offre.setStatut(statut);
		offre.setDateOuverture(ouverture);
		offre.setDateLimite(limite);
		return offre;
	}

	private static Etudiant etudiante(String email) {
		Etudiant etudiante = new Etudiant();
		etudiante.setNom("Test");
		etudiante.setPrenom("Fictive");
		etudiante.setEmail(email);
		etudiante.setPasswordHash("hash-de-test");
		return etudiante;
	}
}
