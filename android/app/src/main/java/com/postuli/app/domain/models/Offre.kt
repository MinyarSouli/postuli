package com.postuli.app.domain.models

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Une offre dans la liste (comme Coin dans Crypto) : juste ce qu'il faut pour afficher une carte. */
data class Offre(
    val id: Long,
    val titre: String,
    val type: TypeOffre?,
    val domaine: String?,
    val etablissement: Etablissement,
    val nbPlaces: Int?,
    val dateOuverture: LocalDate?,
    val dateLimite: LocalDate?,
    val statut: StatutOffre?,
    /** Ville de l'offre (correctif 06) ; par défaut celle de l'établissement. */
    val ville: String = etablissement.ville
)

/** Nombre de jours avant la date limite (0 = aujourd'hui, négatif = dépassée), ou null sans date limite. */
fun joursAvantLimite(dateLimite: LocalDate?, aujourdhui: LocalDate = LocalDate.now()): Long? =
    dateLimite?.let { ChronoUnit.DAYS.between(aujourdhui, it) }
