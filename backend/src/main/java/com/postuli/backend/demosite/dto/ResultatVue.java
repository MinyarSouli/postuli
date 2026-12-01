package com.postuli.backend.demosite.dto;

import com.postuli.backend.demosite.CandidatureDemo;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import lombok.Value;

/**
 * Une ligne de la page publique Résultats (correctif 06) : numéro de dossier et décision. Le surveillant lit
 * data-numero, data-decision (code ACCEPTEE, REFUSEE, LISTE_ATTENTE) et l'instant ISO de la décision.
 */
@Value
public class ResultatVue {
	private static final DateTimeFormatter FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Africa/Tunis"));

	String numero;
	String appelTitre;
	String decision;
	String libelle;
	/** Instant ISO-8601 (attribut datetime), ex. 2026-12-02T09:15:00Z. */
	String decideLeIso;
	String decideLe;

	public static ResultatVue depuis(CandidatureDemo candidature) {
		return new ResultatVue(candidature.getNumero(), candidature.getAppel().getTitre(),
				candidature.getDecision().name(), candidature.getDecision().getLibelle(),
				candidature.getDecideLe().toString(), FORMAT.format(candidature.getDecideLe()));
	}
}
