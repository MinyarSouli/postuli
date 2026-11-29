package com.postuli.app.domain.models

import java.time.Instant
import java.time.LocalDate

/**
 * Le dossier unique de l'étudiante (BF3, BF4, BF6). Tous les champs sont facultatifs :
 * le dossier se remplit petit à petit, la complétude dit ce qui manque.
 */
data class Dossier(
    // Informations personnelles (BF3)
    val cin: String? = null,
    val dateNaissance: LocalDate? = null,
    val lieuNaissance: String? = null,
    val telephone: String? = null,
    val adresse: String? = null,
    // Parcours (BF4)
    val bacSection: String? = null,
    val bacAnnee: Int? = null,
    val bacMoyenne: Double? = null,
    val licence: String? = null,
    val parcours: String? = null,
    val etablissementOrigine: String? = null,
    val moyL1: Double? = null,
    val moyL2: Double? = null,
    val moyL3: Double? = null,
    /** Code de la mention : P, AB, B ou TB. */
    val mention: String? = null,
    /** PRINCIPALE ou CONTROLE. */
    val session: String? = null,
    val nbRedoublements: Int? = null,
    val anneeObtention: Int? = null,
    // Préférences (BF6)
    val domaines: List<String> = emptyList(),
    val typesSouhaites: List<TypeOffre> = emptyList(),
    val villes: List<String> = emptyList(),
    // Synchronisation
    /** Numéro de version donné par le serveur (augmente à chaque enregistrement réussi). */
    val version: Int = 0,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    /** Message du serveur si l'envoi a été refusé (syncStatus = FAILED). */
    val messageErreur: String? = null,
    /** Dernière fois que le dossier a été reçu du serveur. */
    val misAJourLe: Instant? = null
)
