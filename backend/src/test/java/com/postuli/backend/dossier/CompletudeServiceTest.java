package com.postuli.backend.dossier;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import com.postuli.backend.dossier.dto.CompletudeDto;
import org.junit.jupiter.api.Test;

/** Teste le calcul de complétude sans base ni Spring (simple objet Java). Les valeurs sont fictives. */
class CompletudeServiceTest {

	private final CompletudeService completudeService = new CompletudeService();

	@Test
	void dossierVide_zeroPourcent_toutEstManquantSaufLaLettre() {
		CompletudeDto completude = completudeService.calculer(new Dossier());

		assertThat(completude.pourcentage()).isZero();
		assertThat(completude.champsManquants()).hasSize(18).startsWith("cin").contains("moyL3");
		assertThat(completude.piecesManquantes()).hasSize(7).doesNotContain(TypeDocument.LETTRE);
	}

	@Test
	void dossierComplet_sansLettre_centPourcent() {
		Dossier dossier = dossierRempli();
		for (TypeDocument type : TypeDocument.values()) {
			if (type != TypeDocument.LETTRE) {
				dossier.addDocument(document(type));
			}
		}

		CompletudeDto completude = completudeService.calculer(dossier);

		assertThat(completude.pourcentage()).isEqualTo(100);
		assertThat(completude.champsManquants()).isEmpty();
		assertThat(completude.piecesManquantes()).isEmpty();
	}

	@Test
	void unChampVideEtUnePieceAbsente_arrondiVersLeBas() {
		Dossier dossier = dossierRempli();
		dossier.setMoyL3(null);
		dossier.setAdresse("   ");
		for (TypeDocument type : TypeDocument.values()) {
			if (type != TypeDocument.PHOTO) {
				dossier.addDocument(document(type));
			}
		}

		CompletudeDto completude = completudeService.calculer(dossier);

		// 22 éléments présents sur 25 → 88 %
		assertThat(completude.pourcentage()).isEqualTo(88);
		assertThat(completude.champsManquants()).containsExactly("adresse", "moyL3");
		assertThat(completude.piecesManquantes()).containsExactly(TypeDocument.PHOTO);
	}

	/** Dossier fictif dont les 18 champs comptés sont remplis. */
	private static Dossier dossierRempli() {
		Dossier dossier = new Dossier();
		dossier.setCin("00000000");
		dossier.setDateNaissance(LocalDate.of(2004, 1, 1));
		dossier.setLieuNaissance("Ville fictive");
		dossier.setTelephone("+216 00 000 000");
		dossier.setAdresse("Adresse fictive");
		dossier.setBacSection("Section fictive");
		dossier.setBacAnnee(2022);
		dossier.setBacMoyenne(12.0);
		dossier.setLicence("Licence fictive");
		dossier.setParcours("Parcours fictif");
		dossier.setEtablissementOrigine("Établissement fictif");
		dossier.setMoyL1(11.0);
		dossier.setMoyL2(12.0);
		dossier.setMoyL3(13.0);
		dossier.setMention("AB");
		dossier.setSession("PRINCIPALE");
		dossier.setNbRedoublements(0);
		dossier.setAnneeObtention(2025);
		return dossier;
	}

	private static Document document(TypeDocument type) {
		Document document = new Document();
		document.setType(type);
		return document;
	}
}
