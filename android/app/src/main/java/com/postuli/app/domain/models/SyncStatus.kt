package com.postuli.app.domain.models

/**
 * État de synchronisation d'une donnée modifiée sur le téléphone (section 6.2).
 * - SYNCED : identique à ce que le serveur a enregistré ;
 * - PENDING : modifiée sur le téléphone, en attente d'envoi par SyncWorker ;
 * - FAILED : refusée par le serveur (message dans messageErreur) ; l'étudiante doit corriger.
 */
enum class SyncStatus {
    SYNCED,
    PENDING,
    FAILED
}
