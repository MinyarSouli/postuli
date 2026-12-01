package com.postuli.backend.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Noms de domaines et de villes sans doublon d'écriture (correctif 06). */
class LibellesTest {

	@Test
	void cle_ignoreMajusculesAccentsEtEspaces() {
		assertThat(Libelles.cle("  Génie   CIVIL ")).isEqualTo("genie civil");
		assertThat(Libelles.cle("Kébili")).isEqualTo(Libelles.cle("kebili"));
	}

	@Test
	void versConnu_garderLEcritureDejaConnue_sinonLaSaisieNettoyee() {
		List<String> connus = List.of("informatique", "génie civil");
		assertThat(Libelles.versConnu("Informatique ", connus)).isEqualTo("informatique");
		assertThat(Libelles.versConnu("GENIE  civil", connus)).isEqualTo("génie civil");
		assertThat(Libelles.versConnu("  Réseaux   et télécommunications ", connus)).isEqualTo("Réseaux et télécommunications");
		assertThat(Libelles.versConnu("   ", connus)).isNull();
	}

	@Test
	void contient_avecLaMemeCle() {
		assertThat(Libelles.contient(List.of("Informatique"), "informatique")).isTrue();
		assertThat(Libelles.contient(List.of("Kebili"), "Kébili")).isTrue();
		assertThat(Libelles.contient(List.of("gestion"), "finance")).isFalse();
		assertThat(Libelles.contient(List.of("gestion"), null)).isFalse();
	}
}
