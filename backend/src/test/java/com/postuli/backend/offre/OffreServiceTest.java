package com.postuli.backend.offre;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.offre.dto.OffreDetailDto;
import com.postuli.backend.offre.dto.OffreResumeDto;
import com.postuli.backend.offre.mapper.OffreMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Teste les règles de consultation des offres sur une vraie base H2 : filtres, exclusion des A_VALIDER,
 * offres ouvertes, tri et erreur 404. Toutes les données ci-dessous sont fictives.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({OffreService.class, OffreMapper.class})
class OffreServiceTest {

	@Autowired
	private OffreService offreService;

	@Autowired
	private OffreRepository offreRepository;

	@Autowired
	private EtablissementRepository etablissementRepository;

	@Autowired
	private EntityManager entityManager;

	private final LocalDate aujourdhui = LocalDate.now();

	private Offre ouverteNabeul;
	private Offre expireeNabeul;
	private Offre fermeeTunis;
	private Offre aValiderTunis;

	@BeforeEach
	void preparerOffres() {
		Etablissement nabeul = etablissementRepository.save(new Etablissement("Institut Test (fictif)", "Nabeul", null));
		Etablissement tunis = etablissementRepository.save(new Etablissement("École Test (fictive)", "Tunis", null));

		ouverteNabeul = offre(nabeul, TypeOffre.MASTERE_PRO, "informatique", aujourdhui.plusDays(30), StatutOffre.OUVERTE);
		ouverteNabeul.addCondition(new ConditionOffre(TypeCondition.MOYENNE_MIN, "12", CibleCondition.MOY_L3));
		ouverteNabeul.addPieceRequise(TypeDocument.CIN);
		expireeNabeul = offre(nabeul, TypeOffre.MASTERE_RECHERCHE, "informatique", aujourdhui.minusDays(1), StatutOffre.OUVERTE);
		fermeeTunis = offre(tunis, TypeOffre.INGENIEUR, "reseaux", aujourdhui.plusDays(5), StatutOffre.FERMEE);
		aValiderTunis = offre(tunis, TypeOffre.MASTERE_PRO, "informatique", null, StatutOffre.A_VALIDER);

		offreRepository.saveAll(List.of(ouverteNabeul, expireeNabeul, fermeeTunis, aValiderTunis));
		entityManager.flush();
		entityManager.clear();
	}

	@Test
	void sansFiltre_exclutLesOffresAValider_etTrieParDateLimite() {
		List<OffreResumeDto> offres = offreService.listerOffres(null, null, null, false);

		assertThat(offres).extracting(OffreResumeDto::id)
				.containsExactly(expireeNabeul.getId(), fermeeTunis.getId(), ouverteNabeul.getId());
	}

	@Test
	void ouvertes_gardeSeulementLesOffresOuvertesNonExpirees() {
		List<OffreResumeDto> offres = offreService.listerOffres(null, null, null, true);

		assertThat(offres).extracting(OffreResumeDto::id).containsExactly(ouverteNabeul.getId());
	}

	@Test
	void filtresDomaineTypeVille_ignorentLesMajuscules() {
		assertThat(offreService.listerOffres("INFORMATIQUE", null, null, false)).hasSize(2);
		assertThat(offreService.listerOffres(null, TypeOffre.INGENIEUR, null, false))
				.extracting(OffreResumeDto::id).containsExactly(fermeeTunis.getId());
		assertThat(offreService.listerOffres(null, null, "tunis", false))
				.extracting(OffreResumeDto::id).containsExactly(fermeeTunis.getId());
		assertThat(offreService.listerOffres("informatique", TypeOffre.MASTERE_PRO, "Nabeul", true))
				.singleElement()
				.satisfies(o -> assertThat(o.etablissement().ville()).isEqualTo("Nabeul"));
	}

	@Test
	void detail_contientConditionsPiecesEtFormule() {
		OffreDetailDto detail = offreService.getOffre(ouverteNabeul.getId());

		assertThat(detail.conditions()).singleElement().satisfies(c -> {
			assertThat(c.type()).isEqualTo(TypeCondition.MOYENNE_MIN);
			assertThat(c.cible()).isEqualTo(CibleCondition.MOY_L3);
		});
		assertThat(detail.piecesRequises()).containsExactly(TypeDocument.CIN);
		assertThat(detail.formuleScore()).containsEntry("diviseur", 4);
		assertThat(detail.seuilAnneePrecedente()).isNull();
	}

	@Test
	void detail_offreInexistanteOuAValider_leveIntrouvable() {
		assertThatThrownBy(() -> offreService.getOffre(999_999L))
				.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> offreService.getOffre(aValiderTunis.getId()))
				.isInstanceOf(RessourceIntrouvableException.class);
	}

	private Offre offre(Etablissement etablissement, TypeOffre type, String domaine, LocalDate dateLimite,
			StatutOffre statut) {
		Offre offre = new Offre();
		offre.setEtablissement(etablissement);
		offre.setTitre("Offre de test (fictive)");
		offre.setType(type);
		offre.setDomaine(domaine);
		offre.setDateLimite(dateLimite);
		offre.setStatut(statut);
		offre.getFormuleScore().put("diviseur", 4);
		return offre;
	}
}
