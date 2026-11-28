package com.postuli.backend.dossier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.offre.TypeOffre;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

/** Vérifie le dossier (listes en @ElementCollection, documents) et l'unicité de l'email (base H2). */
@DataJpaTest
@ActiveProfiles("test")
class DossierRepositoryTest {

	@Autowired
	private DossierRepository dossierRepository;

	@Autowired
	private EtudiantRepository etudiantRepository;

	@Autowired
	private EntityManager entityManager;

	@Test
	void enregistreDossierAvecPreferencesEtDocuments() {
		Etudiant etudiante = etudiantRepository.save(etudiante("test@example.com"));

		Dossier dossier = new Dossier();
		dossier.setEtudiant(etudiante);
		dossier.setMoyL3(14.0);
		dossier.getDomaines().add("informatique");
		dossier.getTypesSouhaites().add(TypeOffre.MASTERE_PRO);
		dossier.getTypesSouhaites().add(TypeOffre.INGENIEUR);
		dossier.getVilles().add("Nabeul");
		Document cin = new Document();
		cin.setType(TypeDocument.CIN);
		cin.setNomFichier("cin.pdf");
		cin.setChemin("uploads/test/cin.pdf");
		cin.setTaille(1024);
		dossier.addDocument(cin);
		dossierRepository.save(dossier);
		entityManager.flush();
		entityManager.clear();

		Dossier relu = dossierRepository.findByEtudiantId(etudiante.getId()).orElseThrow();
		assertThat(relu.getMoyL3()).isEqualTo(14.0);
		assertThat(relu.getDomaines()).containsExactly("informatique");
		assertThat(relu.getTypesSouhaites()).containsExactlyInAnyOrder(TypeOffre.MASTERE_PRO, TypeOffre.INGENIEUR);
		assertThat(relu.getVilles()).containsExactly("Nabeul");
		assertThat(relu.getDocuments()).singleElement()
				.satisfies(d -> {
					assertThat(d.getType()).isEqualTo(TypeDocument.CIN);
					assertThat(d.getUploadedAt()).isNotNull();
				});
	}

	@Test
	void refuseDeuxComptesAvecLeMemeEmail() {
		etudiantRepository.saveAndFlush(etudiante("double@example.com"));

		assertThatThrownBy(() -> etudiantRepository.saveAndFlush(etudiante("double@example.com")))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void retrouveUnCompteParSonEmail() {
		etudiantRepository.save(etudiante("trouve@example.com"));

		assertThat(etudiantRepository.findByEmail("trouve@example.com")).isPresent();
		assertThat(etudiantRepository.findByEmail("absent@example.com")).isEmpty();
	}

	/** Compte fictif utilisé uniquement par ces tests (le hachage réel arrive en phase 4). */
	private Etudiant etudiante(String email) {
		Etudiant etudiante = new Etudiant();
		etudiante.setNom("Test");
		etudiante.setPrenom("Fictive");
		etudiante.setEmail(email);
		etudiante.setPasswordHash("hash-de-test");
		return etudiante;
	}
}
