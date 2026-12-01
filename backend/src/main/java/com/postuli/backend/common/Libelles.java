package com.postuli.backend.common;

import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;

/**
 * Noms de domaines et de villes (correctif 06) : « Informatique », « informatique » et « INFORMATIQUE  » sont le
 * même domaine. La clé ignore les majuscules, les accents et les espaces en trop ; on garde la première écriture
 * connue pour éviter les doublons en base et dans les listes de l'app (même règle : domain/models/Libelles.kt).
 */
public final class Libelles {

	private Libelles() {
	}

	/** Espaces autour retirés et espaces multiples réduits ; null si le texte est vide. */
	public static String propre(String texte) {
		if (texte == null || texte.isBlank()) {
			return null;
		}
		return texte.trim().replaceAll("\\s+", " ");
	}

	/** Clé de comparaison : « Génie  Civil » et « genie civil » ont la même clé. */
	public static String cle(String texte) {
		return Normalizer.normalize(texte == null ? "" : texte, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("\\s+", " ")
				.trim();
	}

	/** Le nom tel qu'il est déjà connu s'il a la même clé, sinon le nom saisi (nettoyé). */
	public static String versConnu(String saisi, Collection<String> connus) {
		String propre = propre(saisi);
		if (propre == null) {
			return null;
		}
		String cle = cle(propre);
		return connus.stream()
				.filter(connu -> connu != null && cle(connu).equals(cle))
				.findFirst()
				.map(Libelles::propre)
				.orElse(propre);
	}

	/** Vrai si [valeurs] contient [cherchee] (même clé). */
	public static boolean contient(Collection<String> valeurs, String cherchee) {
		if (cherchee == null) {
			return false;
		}
		String cle = cle(cherchee);
		return valeurs.stream().anyMatch(valeur -> cle(valeur).equals(cle));
	}
}
