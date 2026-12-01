package com.postuli.backend.demosite.dto;

import com.postuli.backend.demosite.AppelDemo;
import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.offre.CibleCondition;
import com.postuli.backend.offre.TypeCondition;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.Value;

/**
 * Un appel tel que les pages HTML l'affichent. Comme pour l'API, l'entité JPA ne va pas jusqu'à la vue
 * (open-in-view est désactivé : la page ne pourrait pas lire ses relations).
 * Les conditions, pièces et formule sont aussi écrites dans des attributs data-* : c'est ce que lit le surveillant.
 */
@Value
public class AppelVue {

	private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");
	private static final Map<TypeDocument, String> LIBELLES_PIECES = Map.of(
			TypeDocument.CIN, "Carte d'identité", TypeDocument.RELEVE_L1, "Relevé de notes L1",
			TypeDocument.RELEVE_L2, "Relevé de notes L2", TypeDocument.RELEVE_L3, "Relevé de notes L3",
			TypeDocument.DIPLOME, "Diplôme ou attestation", TypeDocument.CV, "CV",
			TypeDocument.PHOTO, "Photo", TypeDocument.LETTRE, "Lettre de motivation");
	private static final Map<CibleCondition, String> LIBELLES_CIBLES = Map.of(
			CibleCondition.MOY_L1, "moyenne de L1", CibleCondition.MOY_L2, "moyenne de L2",
			CibleCondition.MOY_L3, "moyenne de L3", CibleCondition.MOY_GENERALE, "moyenne générale (L1 + L2 + L3) / 3",
			CibleCondition.SCORE, "score");

	Long id;
	String site;
	String segment;
	String titre;
	String domaine;
	/** Gouvernorat (correctif 06) ; null pour un appel publié avant. */
	String ville;
	String typeFormation;
	/** Jour de publication (heure de Tunis) : date d'ouverture des candidatures. */
	LocalDate dateOuverture;
	LocalDate dateLimite;
	String description;
	boolean ouvert;
	/** Lien « Postuler », ex. /demo/iset-a/candidature?appel=4. */
	String lienPostuler;
	List<ConditionVue> conditions;
	List<PieceVue> pieces;
	/** null si l'appel n'a pas de formule (appels publiés avant le correctif 03). */
	FormuleVue formule;
	String seuil;

	/** Une condition : code, valeur et cible (pour le surveillant), et la phrase affichée. */
	@Value
	public static class ConditionVue {
		String type;
		String valeur;
		String cible;
		String texte;
	}

	@Value
	public static class PieceVue {
		String code;
		String libelle;
	}

	@Value
	public static class FormuleVue {
		String l1;
		String l2;
		String l3;
		String diviseur;
		String texte;
	}

	public static AppelVue depuis(AppelDemo appel, LocalDate aujourdhui) {
		return new AppelVue(appel.getId(), appel.getSite().getNom(), appel.getSite().getSegment(), appel.getTitre(),
				appel.getDomaine(), appel.getVille(), appel.getTypeFormation(), LocalDate.ofInstant(appel.getPublieLe(), TUNIS),
				appel.getDateLimite(), appel.getDescription(), appel.estOuvert(aujourdhui),
				appel.getSite().lienCandidature(appel.getId()), conditions(appel), pieces(appel), formule(appel),
				nombre(appel.getSeuilAnneePrecedente()));
	}

	private static List<ConditionVue> conditions(AppelDemo appel) {
		List<ConditionVue> conditions = new ArrayList<>();
		for (String licence : appel.getLicences()) {
			conditions.add(new ConditionVue(TypeCondition.LICENCE_ACCEPTEE.name(), licence, null, "Licence acceptée : " + licence));
		}
		if (appel.getMoyenneMin() != null && appel.getCibleMoyenne() != null) {
			String valeur = nombre(appel.getMoyenneMin());
			conditions.add(new ConditionVue(TypeCondition.MOYENNE_MIN.name(), valeur, appel.getCibleMoyenne().name(),
					"Au moins " + valeur + "/20 en " + LIBELLES_CIBLES.get(appel.getCibleMoyenne())));
		}
		if (appel.getRedoublementsMax() != null) {
			String valeur = String.valueOf(appel.getRedoublementsMax());
			conditions.add(new ConditionVue(TypeCondition.REDOUBLEMENTS_MAX.name(), valeur, null,
					"Redoublements : " + valeur + " au maximum"));
		}
		return conditions;
	}

	private static List<PieceVue> pieces(AppelDemo appel) {
		return appel.getPieces().stream().sorted()
				.map(piece -> new PieceVue(piece.name(), LIBELLES_PIECES.get(piece)))
				.toList();
	}

	private static FormuleVue formule(AppelDemo appel) {
		if (appel.getCoefL1() == null || appel.getCoefL2() == null || appel.getCoefL3() == null) {
			return null;
		}
		double somme = appel.getCoefL1() + appel.getCoefL2() + appel.getCoefL3();
		if (somme <= 0) {
			return null;
		}
		String l1 = nombre(appel.getCoefL1());
		String l2 = nombre(appel.getCoefL2());
		String l3 = nombre(appel.getCoefL3());
		String diviseur = nombre(somme);
		return new FormuleVue(l1, l2, l3, diviseur,
				"Score = (" + l1 + " × L1 + " + l2 + " × L2 + " + l3 + " × L3) / " + diviseur);
	}

	/** 12.0 → « 12 », 12.5 → « 12.5 » : lisible et relu tel quel par le surveillant. */
	static String nombre(Double valeur) {
		return valeur == null ? null : BigDecimal.valueOf(valeur).stripTrailingZeros().toPlainString();
	}
}
