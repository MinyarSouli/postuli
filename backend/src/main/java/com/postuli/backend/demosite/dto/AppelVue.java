package com.postuli.backend.demosite.dto;

import com.postuli.backend.demosite.AppelDemo;
import java.time.LocalDate;
import lombok.Value;

/**
 * Un appel tel que les pages HTML l'affichent. Comme pour l'API, l'entité JPA ne va pas jusqu'à la vue
 * (open-in-view est désactivé : la page ne pourrait pas lire ses relations).
 */
@Value
public class AppelVue {
	Long id;
	String site;
	String segment;
	String titre;
	String domaine;
	String typeFormation;
	LocalDate dateLimite;
	String description;
	boolean ouvert;

	public static AppelVue depuis(AppelDemo appel, LocalDate aujourdhui) {
		return new AppelVue(appel.getId(), appel.getSite().getNom(), appel.getSite().getSegment(), appel.getTitre(),
				appel.getDomaine(), appel.getTypeFormation(), appel.getDateLimite(), appel.getDescription(),
				appel.estOuvert(aujourdhui));
	}
}
