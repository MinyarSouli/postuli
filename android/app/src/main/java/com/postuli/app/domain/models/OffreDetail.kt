package com.postuli.app.domain.models

import java.time.Instant
import java.time.LocalDate

/** Détail d'une offre (comme CoinDetail dans Crypto) : conditions, pièces, formule et seuil pour le juge. */
data class OffreDetail(
    val id: Long,
    val titre: String,
    val type: TypeOffre?,
    val domaine: String?,
    val etablissement: Etablissement,
    val nbPlaces: Int?,
    val dateOuverture: LocalDate?,
    val dateLimite: LocalDate?,
    val lienOfficiel: String?,
    val statut: StatutOffre?,
    val conditions: List<Condition>,
    /** Types de documents demandés (CIN, RELEVE_L1, ... ). */
    val piecesRequises: List<String>,
    /** Coefficients du score, tels que publiés par l'établissement (ex. moy_l3 = 2, diviseur = 4). */
    val formuleScore: Map<String, Any>,
    /** Seuil d'admission de l'année précédente ; null s'il est inconnu (pas d'estimation possible). */
    val seuilAnneePrecedente: Double?,
    /** Moment où ce détail a été téléchargé pour la dernière fois (affiché « mis à jour il y a X »). */
    val misAJourLe: Instant,
    /** Ville de l'offre (correctif 06) ; par défaut celle de l'établissement. */
    val ville: String = etablissement.ville
)
