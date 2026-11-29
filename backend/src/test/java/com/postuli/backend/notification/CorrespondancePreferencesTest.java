package com.postuli.backend.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.TypeOffre;
import org.junit.jupiter.api.Test;

/** Règle BF22 : préférences seulement, liste vide = pas de filtre, au moins une préférence. Données FICTIVES. */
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
	void uneSeulePreference_suffitSiElleCorrespond() {
		Dossier dossier = new Dossier();
		dossier.getTypesSouhaites().add(TypeOffre.MASTERE_PRO);
		assertThat(CorrespondancePreferences.correspond(dossier, offre)).isTrue();
		assertThat(CorrespondancePreferences.correspond(dossier, offre("Gestion", TypeOffre.MASTERE_RECHERCHE, "Tunis"))).isFalse();
	}
}
