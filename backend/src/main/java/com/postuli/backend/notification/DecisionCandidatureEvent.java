package com.postuli.backend.notification;

/**
 * Publié quand le surveillant pose ACCEPTEE, REFUSEE ou LISTE_ATTENTE sur une candidature (correctif 06) ;
 * NotificationService l'écoute après la validation de la transaction et prévient l'étudiante.
 */
public record DecisionCandidatureEvent(Long candidatureId) {
}
