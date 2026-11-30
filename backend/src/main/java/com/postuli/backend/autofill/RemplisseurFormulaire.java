package com.postuli.backend.autofill;

import java.util.Map;

/**
 * Ouvre un formulaire, le remplit et l'envoie ; renvoie le numéro de dossier lu sur la page de confirmation
 * (#numero-dossier, faux site). Implémentation réelle : JsoupRemplisseur (requêtes HTTP) ; les tests en utilisent une fausse.
 */
public interface RemplisseurFormulaire {

	/** [valeurs] : attribut name du champ → valeur. Lance EnvoiAutomatiqueException si l'envoi échoue. */
	String remplirEtEnvoyer(String url, Map<String, String> valeurs);
}
