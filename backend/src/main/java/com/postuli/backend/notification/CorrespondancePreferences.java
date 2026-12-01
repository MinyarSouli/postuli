package com.postuli.backend.notification;

import com.postuli.backend.common.Libelles;
import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.offre.Offre;

/**
 * Une nouvelle offre intéresse-t-elle cette étudiante (BF22) ? On compare seulement ses PRÉFÉRENCES,
 * jamais son éligibilité (section 10 : le juge vit dans l'app, qui l'affiche à l'ouverture de l'offre).
 * Règle (correctif 06) : le DOMAINE de l'offre doit être dans les domaines choisis (aucun domaine choisi = aucune
 * notification) ; types et villes : une liste remplie doit contenir la valeur de l'offre, une liste vide ne filtre pas.
 * Domaines et villes comparés sans majuscules, accents ni espaces en trop (Libelles.cle) ; ville de l'offre, sinon
 * celle de l'établissement.
 * La même règle est appliquée par l'app (domain/models/Preferences.kt).
 */
public final class CorrespondancePreferences {

	private CorrespondancePreferences() {
	}

	public static boolean correspond(Dossier dossier, Offre offre) {
		boolean domaineOk = Libelles.contient(dossier.getDomaines(), offre.getDomaine());
		boolean typeOk = dossier.getTypesSouhaites().isEmpty() || dossier.getTypesSouhaites().contains(offre.getType());
		boolean villeOk = dossier.getVilles().isEmpty() || Libelles.contient(dossier.getVilles(), offre.villeEffective());
		return domaineOk && typeOk && villeOk;
	}
}
