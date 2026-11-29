package com.postuli.backend.autofill;

import static org.assertj.core.api.Assertions.assertThat;

import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.etudiant.Etudiant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Valeurs mises dans les formulaires : format HTML, champs vides ignorés. Données FICTIVES. */
class ValeursDossierTest {

	private static FieldMapping correspondance(String champSite, String champDossier) {
		return new FieldMapping(null, champSite, champDossier);
	}

	@Test
	void valeurs_formatsHtml_etChampsVidesOuInconnusIgnores() {
		Etudiant etudiante = new Etudiant();
		etudiante.setNom("Test");
		etudiante.setPrenom("Fictive");
		etudiante.setEmail("test@example.com");
		Dossier dossier = new Dossier();
		dossier.setCin("00000000");
		dossier.setDateNaissance(LocalDate.of(2004, 3, 12));
		dossier.setMoyL3(14.0);
		dossier.setMoyL2(13.25);

		Map<String, String> valeurs = ValeursDossier.valeurs(List.of(
				correspondance("nomFamille", "nom"),
				correspondance("courriel", "email"),
				correspondance("numCin", "cin"),
				correspondance("naissance", "dateNaissance"),
				correspondance("moy3", "moyL3"),
				correspondance("moy2", "moyL2"),
				correspondance("moy1", "moyL1"),
				correspondance("inconnu", "pointure")), dossier, etudiante);

		assertThat(valeurs).containsExactly(
				Map.entry("nomFamille", "Test"),
				Map.entry("courriel", "test@example.com"),
				Map.entry("numCin", "00000000"),
				Map.entry("naissance", "2004-03-12"),
				Map.entry("moy3", "14"),
				Map.entry("moy2", "13.25"));
	}
}
