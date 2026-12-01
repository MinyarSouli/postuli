package com.postuli.backend.surveillance;

import java.time.Instant;

/**
 * Une ligne lue sur la page Résultats d'un établissement (correctif 06) : numéro de dossier, décision telle
 * qu'écrite (ACCEPTEE, REFUSEE, LISTE_ATTENTE, pas encore vérifiée) et date de la décision (null si absente).
 */
public record ResultatLu(String numero, String decision, Instant decideLe) {
}
