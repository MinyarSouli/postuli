package com.postuli.backend.dossier;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.postuli.backend.dossier.dto.CompletudeDto;
import org.springframework.stereotype.Service;

/**
 * Calcule la complétude du dossier (BF7) : 18 champs personnels et de parcours, et 7 pièces obligatoires.
 * La lettre de motivation est facultative (elle dépend souvent de l'offre) et les préférences ne comptent pas.
 * Pourcentage = éléments présents / 25, arrondi vers le bas : 100 % seulement si tout est rempli.
 */
@Service
public class CompletudeService {

	/** Champs obligatoires, avec leur nom JSON (celui que l'app affiche dans « champs manquants »). */
	private static final Map<String, Function<Dossier, Object>> CHAMPS_OBLIGATOIRES = new LinkedHashMap<>();

	static {
		CHAMPS_OBLIGATOIRES.put("cin", Dossier::getCin);
		CHAMPS_OBLIGATOIRES.put("dateNaissance", Dossier::getDateNaissance);
		CHAMPS_OBLIGATOIRES.put("lieuNaissance", Dossier::getLieuNaissance);
		CHAMPS_OBLIGATOIRES.put("telephone", Dossier::getTelephone);
		CHAMPS_OBLIGATOIRES.put("adresse", Dossier::getAdresse);
		CHAMPS_OBLIGATOIRES.put("bacSection", Dossier::getBacSection);
		CHAMPS_OBLIGATOIRES.put("bacAnnee", Dossier::getBacAnnee);
		CHAMPS_OBLIGATOIRES.put("bacMoyenne", Dossier::getBacMoyenne);
		CHAMPS_OBLIGATOIRES.put("licence", Dossier::getLicence);
		CHAMPS_OBLIGATOIRES.put("parcours", Dossier::getParcours);
		CHAMPS_OBLIGATOIRES.put("etablissementOrigine", Dossier::getEtablissementOrigine);
		CHAMPS_OBLIGATOIRES.put("moyL1", Dossier::getMoyL1);
		CHAMPS_OBLIGATOIRES.put("moyL2", Dossier::getMoyL2);
		CHAMPS_OBLIGATOIRES.put("moyL3", Dossier::getMoyL3);
		CHAMPS_OBLIGATOIRES.put("mention", Dossier::getMention);
		CHAMPS_OBLIGATOIRES.put("session", Dossier::getSession);
		CHAMPS_OBLIGATOIRES.put("nbRedoublements", Dossier::getNbRedoublements);
		CHAMPS_OBLIGATOIRES.put("anneeObtention", Dossier::getAnneeObtention);
	}

	/** Toutes les pièces sauf LETTRE (facultative). */
	private static final Set<TypeDocument> PIECES_OBLIGATOIRES = EnumSet.complementOf(EnumSet.of(TypeDocument.LETTRE));

	public CompletudeDto calculer(Dossier dossier) {
		List<String> champsManquants = new ArrayList<>();
		CHAMPS_OBLIGATOIRES.forEach((nom, lecture) -> {
			Object valeur = lecture.apply(dossier);
			if (valeur == null || (valeur instanceof String texte && texte.isBlank())) {
				champsManquants.add(nom);
			}
		});

		Set<TypeDocument> presentes = dossier.getDocuments().stream()
				.map(Document::getType)
				.collect(Collectors.toCollection(() -> EnumSet.noneOf(TypeDocument.class)));
		List<TypeDocument> piecesManquantes = PIECES_OBLIGATOIRES.stream()
				.filter(type -> !presentes.contains(type))
				.toList();

		int total = CHAMPS_OBLIGATOIRES.size() + PIECES_OBLIGATOIRES.size();
		int remplis = total - champsManquants.size() - piecesManquantes.size();
		return new CompletudeDto(remplis * 100 / total, champsManquants, piecesManquantes);
	}
}
