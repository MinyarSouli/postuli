package com.postuli.backend.notification;

/**
 * Publié quand une candidature passe à ENVOYEE_CONFIRMEE (le faux site a confirmé l'envoi automatique, phase 17).
 * NotificationService prévient l'étudiante (BF23) après la validation de la transaction.
 */
public record EnvoiConfirmeEvent(Long candidatureId) {
}
