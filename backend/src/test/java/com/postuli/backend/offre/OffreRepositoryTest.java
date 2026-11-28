package com.postuli.backend.offre;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import com.postuli.backend.dossier.TypeDocument;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

/** Vérifie l'enregistrement d'une offre avec ses conditions, ses pièces et sa formule JSON (base H2). */
@DataJpaTest
@ActiveProfiles("test")
class OffreRepositoryTest {

	@Autowired
	private OffreRepository offreRepository;

	@Autowired
	private EtablissementRepository etablissementRepository;

	@Autowired
	private EntityManager entityManager;

	@Test
	void enregistreOffreAvecConditionsPiecesEtFormule() {
		Offre offre = offreDeTest();

		Long id = offreRepository.save(offre).getId();
		viderLeCache();

		Offre relue = offreRepository.findById(id).orElseThrow();
		assertThat(relue.getEtablissement().getVille()).isEqualTo("Nabeul");
		assertThat(relue.getConditions()).hasSize(3);
		assertThat(relue.getConditions())
				.filteredOn(c -> c.getType() == TypeCondition.MOYENNE_MIN)
				.singleElement()
				.satisfies(c -> {
					assertThat(c.getValeur()).isEqualTo("12");
					assertThat(c.getCible()).isEqualTo(CibleCondition.MOY_L3);
				});
		assertThat(relue.getPiecesRequises())
				.extracting(PieceRequise::getTypeDocument)
				.containsExactlyInAnyOrder(TypeDocument.CIN, TypeDocument.DIPLOME);
		assertThat(relue.getFormuleScore()).containsKeys("moy_l3", "diviseur", "bonus_mention");
		assertThat(((Number) relue.getFormuleScore().get("moy_l3")).doubleValue()).isEqualTo(2.0);
		assertThat(relue.getSeuilAnneePrecedente()).isNull();
		assertThat(relue.getUpdatedAt()).isNotNull();
	}

	@Test
	void retirerUneConditionLaSupprimeDeLaBase() {
		Long id = offreRepository.save(offreDeTest()).getId();
		viderLeCache();

		Offre relue = offreRepository.findById(id).orElseThrow();
		relue.getConditions().removeIf(c -> c.getType() == TypeCondition.REDOUBLEMENTS_MAX);
		viderLeCache();

		Long nbConditions = entityManager
				.createQuery("select count(c) from ConditionOffre c where c.offre.id = :id", Long.class)
				.setParameter("id", id)
				.getSingleResult();
		assertThat(nbConditions).isEqualTo(2);
	}

	/** Offre fictive utilisée uniquement par ces tests. */
	private Offre offreDeTest() {
		Etablissement etablissement = etablissementRepository.save(
				new Etablissement("Institut de test (fictif)", "Nabeul", null));

		Offre offre = new Offre();
		offre.setEtablissement(etablissement);
		offre.setTitre("Mastère de test (fictif)");
		offre.setType(TypeOffre.MASTERE_PRO);
		offre.setDomaine("informatique");
		offre.setDateLimite(LocalDate.of(2026, 7, 15));
		offre.setStatut(StatutOffre.OUVERTE);
		offre.addCondition(new ConditionOffre(TypeCondition.LICENCE_ACCEPTEE, "Licence de test", null));
		offre.addCondition(new ConditionOffre(TypeCondition.REDOUBLEMENTS_MAX, "1", null));
		offre.addCondition(new ConditionOffre(TypeCondition.MOYENNE_MIN, "12", CibleCondition.MOY_L3));
		offre.addPieceRequise(TypeDocument.CIN);
		offre.addPieceRequise(TypeDocument.DIPLOME);

		Map<String, Object> formule = new LinkedHashMap<>();
		formule.put("moy_l1", 1);
		formule.put("moy_l2", 1);
		formule.put("moy_l3", 2);
		formule.put("diviseur", 4);
		formule.put("bonus_mention", Map.of("AB", 0.5, "B", 1));
		offre.setFormuleScore(formule);
		return offre;
	}

	/** Écrit les changements en base puis vide le cache JPA, pour relire vraiment depuis la base. */
	private void viderLeCache() {
		entityManager.flush();
		entityManager.clear();
	}
}
