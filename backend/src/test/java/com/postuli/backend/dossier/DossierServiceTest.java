package com.postuli.backend.dossier;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.postuli.backend.dossier.dto.DossierDto;
import com.postuli.backend.dossier.dto.DossierRequestDto;
import com.postuli.backend.dossier.mapper.DossierMapper;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.offre.TypeOffre;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Teste la lecture et l'enregistrement du dossier sur une base H2. Les données sont fictives. */
@DataJpaTest
@ActiveProfiles("test")
@Import({DossierService.class, DossierMapper.class, CompletudeService.class})
class DossierServiceTest {

	@Autowired
	private DossierService dossierService;

	@Autowired
	private DossierRepository dossierRepository;

	@Autowired
	private EtudiantRepository etudiantRepository;

	@Autowired
	private EntityManager entityManager;

	private Long etudiantId;

	@BeforeEach
	void creerEtudiante() {
		Etudiant etudiante = new Etudiant();
		etudiante.setNom("Test");
		etudiante.setPrenom("Fictive");
		etudiante.setEmail("dossier@example.com");
		etudiante.setPasswordHash("hash-de-test");
		etudiantId = etudiantRepository.save(etudiante).getId();
	}

	@Test
	void sansDossier_renvoieUnDossierVide_sansLeCreerEnBase() {
		DossierDto dossier = dossierService.getDossier(etudiantId);

		assertThat(dossier.id()).isNull();
		assertThat(dossier.version()).isZero();
		assertThat(dossier.domaines()).isEmpty();
		assertThat(dossier.documents()).isEmpty();
		assertThat(dossier.completude().pourcentage()).isZero();
		assertThat(dossierRepository.findByEtudiantId(etudiantId)).isEmpty();
	}

	@Test
	void enregistrer_creeLeDossier_puisAugmenteLaVersion_etRemplaceLesListes() {
		DossierDto premier = dossierService.enregistrer(etudiantId, requete("  00000000 ", "   ",
				List.of(" informatique ", "informatique"), List.of(TypeOffre.MASTERE_PRO), List.of("Nabeul")));

		assertThat(premier.id()).isNotNull();
		assertThat(premier.version()).isEqualTo(1);
		assertThat(premier.updatedAt()).isNotNull();
		assertThat(premier.cin()).isEqualTo("00000000");
		assertThat(premier.adresse()).isNull();
		assertThat(premier.domaines()).containsExactly("informatique");
		assertThat(premier.completude().champsManquants()).contains("adresse").doesNotContain("cin", "moyL3");

		entityManager.flush();
		entityManager.clear();

		DossierDto second = dossierService.enregistrer(etudiantId, requete("00000000", "Adresse fictive",
				List.of("gestion"), List.of(TypeOffre.INGENIEUR, TypeOffre.MASTERE_RECHERCHE), null));

		assertThat(second.id()).isEqualTo(premier.id());
		assertThat(second.version()).isEqualTo(2);
		assertThat(second.domaines()).containsExactly("gestion");
		assertThat(second.typesSouhaites()).containsExactlyInAnyOrder(TypeOffre.INGENIEUR, TypeOffre.MASTERE_RECHERCHE);
		assertThat(second.villes()).isEmpty();
		assertThat(dossierService.getDossier(etudiantId).adresse()).isEqualTo("Adresse fictive");
	}

	private static DossierRequestDto requete(String cin, String adresse, List<String> domaines,
			List<TypeOffre> types, List<String> villes) {
		return new DossierRequestDto(cin, null, null, null, adresse, null, 2022, 12.5, null, null, null,
				11.0, 12.0, 13.5, "AB", "PRINCIPALE", 0, 2025, domaines, types, villes);
	}
}
