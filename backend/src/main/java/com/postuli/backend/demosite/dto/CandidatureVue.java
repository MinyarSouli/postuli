package com.postuli.backend.demosite.dto;

import com.postuli.backend.demosite.CandidatureDemo;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import lombok.Value;

/** Une candidature reçue, telle que la page de confirmation et la page d'administration l'affichent. */
@Value
public class CandidatureVue {
	private static final DateTimeFormatter FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Africa/Tunis"));

	String numero;
	String site;
	String segment;
	String appelTitre;
	/** Date et heure de réception, heure de Tunis, ex. « 29/11/2026 14:05 ». */
	String recueLe;
	/** Nom du champ du formulaire → valeur reçue. */
	Map<String, Object> donnees;

	public static CandidatureVue depuis(CandidatureDemo candidature) {
		return new CandidatureVue(candidature.getNumero(), candidature.getSite().getNom(),
				candidature.getSite().getSegment(), candidature.getAppel().getTitre(),
				FORMAT.format(candidature.getRecueLe()), candidature.getDonnees());
	}
}
