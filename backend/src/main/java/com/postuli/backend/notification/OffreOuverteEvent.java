package com.postuli.backend.notification;

/**
 * Publié par OffreService quand une offre devient OUVERTE (créée ouverte, ou validée par l'administrateur).
 * NotificationService l'écoute APRÈS la validation de la transaction : on ne notifie jamais une offre
 * dont l'enregistrement aurait échoué.
 */
public record OffreOuverteEvent(Long offreId) {
}
