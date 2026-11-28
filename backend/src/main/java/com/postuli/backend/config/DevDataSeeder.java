package com.postuli.backend.config;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.offre.CibleCondition;
import com.postuli.backend.offre.ConditionOffre;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.SourceOffre;
import com.postuli.backend.offre.StatutOffre;
import com.postuli.backend.offre.TypeCondition;
import com.postuli.backend.offre.TypeOffre;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Jeu de données de TEST, chargé seulement avec le profil "dev" et seulement si aucune offre n'existe.
 * Tous les établissements, offres, conditions, formules et seuils sont FICTIFS : ils servent à tester
 * les écrans, les filtres et le juge, et ne représentent aucun appel réel.
 * Les dates sont calculées à partir du jour du démarrage, pour que les offres « ouvertes » le restent.
 */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder implements CommandLineRunner {

	private final EtablissementRepository etablissementRepository;
	private final OffreRepository offreRepository;

	@Override
	@Transactional
	public void run(String... args) {
		if (offreRepository.count() > 0) {
			return;
		}
		LocalDate aujourdhui = LocalDate.now();

		Etablissement a = etablissementRepository.save(
				new Etablissement("Institut Exemple A (fictif)", "Nabeul", "https://exemple-a.invalid"));
		Etablissement b = etablissementRepository.save(
				new Etablissement("École Exemple B (fictive)", "Tunis", "https://exemple-b.invalid"));
		Etablissement c = etablissementRepository.save(
				new Etablissement("Faculté Exemple C (fictive)", "Sousse", "https://exemple-c.invalid"));

		// 1. Mastère pro ouvert, seuil connu : estimation des chances possible.
		Offre o1 = offre(a, "Mastère professionnel en développement logiciel (fictif)", TypeOffre.MASTERE_PRO,
				"informatique", 30, aujourdhui.minusDays(10), aujourdhui.plusDays(40), StatutOffre.OUVERTE);
		o1.addCondition(new ConditionOffre(TypeCondition.LICENCE_ACCEPTEE, "Licence en informatique de gestion", null));
		o1.addCondition(new ConditionOffre(TypeCondition.LICENCE_ACCEPTEE, "Licence en sciences de l'informatique", null));
		o1.addCondition(new ConditionOffre(TypeCondition.REDOUBLEMENTS_MAX, "1", null));
		o1.addCondition(new ConditionOffre(TypeCondition.MOYENNE_MIN, "12", CibleCondition.MOY_L3));
		pieces(o1, TypeDocument.CIN, TypeDocument.RELEVE_L1, TypeDocument.RELEVE_L2, TypeDocument.RELEVE_L3,
				TypeDocument.DIPLOME, TypeDocument.CV);
		o1.setFormuleScore(formule(1, 1, 2, 4, true, 1));
		o1.setSeuilAnneePrecedente(13.0);

		// 2. Mastère recherche ouvert, seuil inconnu : « estimation indisponible ».
		Offre o2 = offre(a, "Mastère de recherche en science des données (fictif)", TypeOffre.MASTERE_RECHERCHE,
				"informatique", 20, aujourdhui.minusDays(5), aujourdhui.plusDays(25), StatutOffre.OUVERTE);
		o2.addCondition(new ConditionOffre(TypeCondition.PARCOURS_ACCEPTE, "Développement des systèmes d'information", null));
		o2.addCondition(new ConditionOffre(TypeCondition.PARCOURS_ACCEPTE, "Business intelligence", null));
		o2.addCondition(new ConditionOffre(TypeCondition.ANNEE_MIN, String.valueOf(aujourdhui.getYear() - 2), null));
		o2.addCondition(new ConditionOffre(TypeCondition.MOYENNE_MIN, "11", CibleCondition.MOY_GENERALE));
		pieces(o2, TypeDocument.CIN, TypeDocument.RELEVE_L3, TypeDocument.DIPLOME, TypeDocument.LETTRE);
		o2.setFormuleScore(formule(1, 1, 1, 3, false, 0));

		// 3. Cycle ingénieur ouvert, condition sur le score lui-même.
		Offre o3 = offre(b, "Cycle ingénieur en informatique (fictif)", TypeOffre.INGENIEUR,
				"informatique", 40, aujourdhui.minusDays(15), aujourdhui.plusDays(15), StatutOffre.OUVERTE);
		o3.addCondition(new ConditionOffre(TypeCondition.LICENCE_ACCEPTEE, "Licence en sciences de l'informatique", null));
		o3.addCondition(new ConditionOffre(TypeCondition.REDOUBLEMENTS_MAX, "0", null));
		o3.addCondition(new ConditionOffre(TypeCondition.MOYENNE_MIN, "12", CibleCondition.SCORE));
		pieces(o3, TypeDocument.CIN, TypeDocument.RELEVE_L1, TypeDocument.RELEVE_L2, TypeDocument.RELEVE_L3,
				TypeDocument.DIPLOME, TypeDocument.PHOTO);
		o3.setFormuleScore(formule(1, 2, 2, 5, true, 1));
		o3.setSeuilAnneePrecedente(14.5);

		// 4. Mastère pro fermé : date limite dépassée.
		Offre o4 = offre(b, "Mastère professionnel en réseaux et sécurité (fictif)", TypeOffre.MASTERE_PRO,
				"reseaux", 25, aujourdhui.minusDays(60), aujourdhui.minusDays(20), StatutOffre.FERMEE);
		o4.addCondition(new ConditionOffre(TypeCondition.LICENCE_ACCEPTEE, "Licence en réseaux informatiques", null));
		o4.addCondition(new ConditionOffre(TypeCondition.MOYENNE_MIN, "10", CibleCondition.MOY_L2));
		pieces(o4, TypeDocument.CIN, TypeDocument.RELEVE_L2, TypeDocument.RELEVE_L3, TypeDocument.DIPLOME);
		o4.setFormuleScore(formule(1, 1, 1, 3, true, 0.5));
		o4.setSeuilAnneePrecedente(12.0);

		// 5. Mastère pro dont la date limite est très proche (pour tester les rappels J-3 / J-1).
		Offre o5 = offre(c, "Mastère professionnel en informatique décisionnelle (fictif)", TypeOffre.MASTERE_PRO,
				"gestion", 35, aujourdhui.minusDays(20), aujourdhui.plusDays(2), StatutOffre.OUVERTE);
		o5.addCondition(new ConditionOffre(TypeCondition.LICENCE_ACCEPTEE, "Licence en informatique de gestion", null));
		o5.addCondition(new ConditionOffre(TypeCondition.LICENCE_ACCEPTEE, "Licence en gestion", null));
		o5.addCondition(new ConditionOffre(TypeCondition.REDOUBLEMENTS_MAX, "2", null));
		pieces(o5, TypeDocument.CIN, TypeDocument.RELEVE_L3, TypeDocument.DIPLOME, TypeDocument.CV, TypeDocument.LETTRE);
		o5.setFormuleScore(formule(1, 1, 1, 3, true, 0.5));
		o5.setSeuilAnneePrecedente(11.0);

		// 6. Offre détectée par le surveillant, incomplète, en attente de validation par l'administrateur.
		Offre o6 = offre(c, "Appel à candidature : cycle ingénieur en génie logiciel (fictif)", TypeOffre.INGENIEUR,
				"informatique", null, null, null, StatutOffre.A_VALIDER);
		o6.setSource(SourceOffre.SURVEILLANT);
		o6.setLienOfficiel("https://exemple-c.invalid/appels");

		offreRepository.save(o1);
		offreRepository.save(o2);
		offreRepository.save(o3);
		offreRepository.save(o4);
		offreRepository.save(o5);
		offreRepository.save(o6);
		log.info("Jeu de données de test (fictif) chargé : 3 établissements, 6 offres.");
	}

	private Offre offre(Etablissement etablissement, String titre, TypeOffre type, String domaine, Integer nbPlaces,
			LocalDate ouverture, LocalDate limite, StatutOffre statut) {
		Offre offre = new Offre();
		offre.setEtablissement(etablissement);
		offre.setTitre(titre);
		offre.setType(type);
		offre.setDomaine(domaine);
		offre.setNbPlaces(nbPlaces);
		offre.setDateOuverture(ouverture);
		offre.setDateLimite(limite);
		offre.setStatut(statut);
		offre.setSource(SourceOffre.MANUELLE);
		offre.setLienOfficiel(etablissement.getSiteWeb() + "/appel");
		return offre;
	}

	private void pieces(Offre offre, TypeDocument... types) {
		for (TypeDocument type : types) {
			offre.addPieceRequise(type);
		}
	}

	/** Formule de score fictive au format de la section 6.1 du cahier des charges. */
	private Map<String, Object> formule(double l1, double l2, double l3, double diviseur, boolean bonusMention,
			double malusRedoublement) {
		Map<String, Object> formule = new LinkedHashMap<>();
		formule.put("moy_l1", l1);
		formule.put("moy_l2", l2);
		formule.put("moy_l3", l3);
		formule.put("diviseur", diviseur);
		if (bonusMention) {
			formule.put("bonus_mention", Map.of("AB", 0.5, "B", 1.0, "TB", 1.5));
		}
		if (malusRedoublement > 0) {
			formule.put("malus_redoublement", malusRedoublement);
		}
		return formule;
	}
}
