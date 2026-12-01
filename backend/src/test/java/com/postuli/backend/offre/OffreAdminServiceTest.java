package com.postuli.backend.offre;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.notification.OffreOuverteEvent;
import com.postuli.backend.offre.dto.ConditionRequestDto;
import com.postuli.backend.offre.dto.OffreDetailDto;
import com.postuli.backend.offre.dto.OffreRequestDto;
import com.postuli.backend.offre.mapper.OffreMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/**
 * Administration des offres (phase 15) : liste par statut (A_VALIDER) et PUT pour compléter, valider ou fermer.
 * Données FICTIVES, base H2.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({OffreService.class, OffreMapper.class})
@RecordApplicationEvents
class OffreAdminServiceTest {

	@Autowired
	private ApplicationEvents evenements;

	@Autowired
	private OffreService service;

	@Autowired
	private OffreRepository offreRepository;

	@Autowired
	private EtablissementRepository etablissementRepository;

	private Etablissement etablissement;
	private Offre detectee;

	@BeforeEach
	void preparer() {
		etablissement = etablissementRepository.save(new Etablissement("Établissement de test (fictif)", "Nabeul", null));
		detectee = new Offre();
		detectee.setEtablissement(etablissement);
		detectee.setTitre("Appel détecté (fictif)");
		detectee.setType(TypeOffre.MASTERE_PRO);
		detectee.setDomaine("à préciser");
		detectee.setStatut(StatutOffre.A_VALIDER);
		detectee.setSource(SourceOffre.SURVEILLANT);
		detectee.addCondition(new ConditionOffre(TypeCondition.REDOUBLEMENTS_MAX, "3", null));
		detectee = offreRepository.save(detectee);
	}

	private OffreRequestDto requete(StatutOffre statut) {
		return new OffreRequestDto(etablissement.getId(), "Mastère complété (fictif)", TypeOffre.MASTERE_RECHERCHE,
				"informatique", 20, LocalDate.now().minusDays(1), LocalDate.now().plusDays(30), "https://exemple.invalid",
				statut, List.of(new ConditionRequestDto(TypeCondition.MOYENNE_MIN, "12", CibleCondition.MOY_L3)),
				List.of(TypeDocument.CIN), Map.of("moy_l3", 1, "diviseur", 1), null, null);
	}

	@Test
	void listeAdmin_parStatut_contientLesOffresAValider() {
		assertThat(service.listerOffresAdmin(StatutOffre.A_VALIDER))
				.extracting(o -> o.titre()).containsExactly("Appel détecté (fictif)");
		assertThat(service.listerOffresAdmin(StatutOffre.OUVERTE)).isEmpty();
		assertThat(service.listerOffresAdmin(null)).hasSize(1);
	}

	@Test
	void put_completeEtValide_lOffreDevientVisibleEtRemplaceLesConditions() {
		OffreDetailDto modifiee = service.modifierOffre(detectee.getId(), requete(StatutOffre.OUVERTE));

		assertThat(modifiee.titre()).isEqualTo("Mastère complété (fictif)");
		assertThat(modifiee.statut()).isEqualTo(StatutOffre.OUVERTE);
		assertThat(modifiee.conditions()).singleElement().satisfies(c -> assertThat(c.type()).isEqualTo(TypeCondition.MOYENNE_MIN));
		assertThat(modifiee.piecesRequises()).containsExactly(TypeDocument.CIN);
		// Visible par l'étudiante une fois OUVERTE ; la source reste SURVEILLANT
		assertThat(service.getOffre(detectee.getId()).titre()).isEqualTo("Mastère complété (fictif)");
		assertThat(offreRepository.findById(detectee.getId()).orElseThrow().getSource()).isEqualTo(SourceOffre.SURVEILLANT);
	}

	@Test
	void put_fermer_etOffreInconnue() {
		assertThat(service.modifierOffre(detectee.getId(), requete(StatutOffre.FERMEE)).statut()).isEqualTo(StatutOffre.FERMEE);
		assertThatThrownBy(() -> service.modifierOffre(9999L, requete(StatutOffre.OUVERTE)))
				.isInstanceOf(RessourceIntrouvableException.class);
	}

	@Test
	void validation_publieUneSeuleFoisLEvenementOffreOuverte() {
		service.modifierOffre(detectee.getId(), requete(StatutOffre.OUVERTE));
		// Correction d'une offre déjà ouverte : pas de nouvelle notification
		service.modifierOffre(detectee.getId(), requete(StatutOffre.OUVERTE));

		assertThat(evenements.stream(OffreOuverteEvent.class)).singleElement()
				.satisfies(e -> assertThat(e.offreId()).isEqualTo(detectee.getId()));
	}
}
