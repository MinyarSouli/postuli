package com.postuli.backend.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.TypeOffre;
import org.junit.jupiter.api.Test;

/**
 * Règle BF22 : préférences seulement ; domaine obligatoire (correctif 06) ; types et villes : liste vide = pas de
 * filtre ; noms comparés sans majuscules ni accents ; ville de l'offre sinon de l'établissement. Données FICTIVES.
 */
class CorrespondancePreferencesTest {

	private final Offre offre = offre("Informatique", TypeOffre.MASTERE_PRO, "Nabeul");

	private static Offre offre(String domaine, TypeOffre type, String ville) {
		Offre offre = new Offre();
		offre.setDomaine(domaine);
		offre.setType(type);
		offre.setEtablissement(new Etablissement("Institut Test (fictif)", ville, null));
		return offre;
	}

	@Test
	void aucunePreference_pasDeNotification() {
		assertThat(CorrespondancePreferences.correspond(new Dossier(), offre)).isFalse();
	}

	@Test
	void chaqueListeRemplieDoitCorrespondre_majusculesIgnorees() {
		Dossier dossier = new Dossier();
		dossier.getDomaines().add("informatique");
		dossier.getVilles().add(" NABEUL ");
		assertThat(CorrespondancePreferences.correspond(dossier, offre)).isTrue();

		dossier.getTypesSouhaites().add(TypeOffre.INGENIEUR);
		assertThat(CorrespondancePreferences.correspond(dossier, offre)).isFalse();
	}

	@Test
	void domaineObligatoire_typeOuVilleSeuls_neSuffisentPas() {
		// Correctif 06 : sans domaine choisi, aucune notification (même si le type correspond)
		Dossier dossier = new Dossier();
		dossier.getTypesSouhaites().add(TypeOffre.MASTERE_PRO);
		assertThat(CorrespondancePreferences.correspond(dossier, offre)).isFalse();

		dossier.getDomaines().add("informatique");
		assertThat(CorrespondancePreferences.correspond(dossier, offre)).isTrue();
		assertThat(CorrespondancePreferences.correspond(dossier, offre("Gestion", TypeOffre.MASTERE_PRO, "Tunis"))).isFalse();
	}

	@Test
	void nouveauDomaine_notifieSeulementSIlEstDansLesPreferences_accentsIgnores() {
		Offre reseaux = offre("Réseaux et télécommunications", TypeOffre.MASTERE_PRO, "Sousse");
		Dossier dossier = new Dossier();
		dossier.getDomaines().add("informatique");
		assertThat(CorrespondancePreferences.correspond(dossier, reseaux)).isFalse();

		dossier.getDomaines().add("reseaux  ET telecommunications");
		assertThat(CorrespondancePreferences.correspond(dossier, reseaux)).isTrue();
	}

	@Test
	void villeDeLOffre_prioritaireSurCelleDeLEtablissement() {
		Offre aSfax = offre("informatique", TypeOffre.MASTERE_PRO, "Tunis");
		aSfax.setVille("Sfax");
		Dossier dossier = new Dossier();
		dossier.getDomaines().add("informatique");
		dossier.getVilles().add("sfax");
		assertThat(CorrespondancePreferences.correspond(dossier, aSfax)).isTrue();

		aSfax.setVille(null);
		assertThat(CorrespondancePreferences.correspond(dossier, aSfax)).isFalse();
	}
}
