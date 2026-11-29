package com.postuli.app.domain.models

import java.time.LocalDate

/**
 * Règles pour postuler, reprises du serveur (POST /candidatures) : on ne postule qu'à une offre OUVERTE,
 * dont la date d'ouverture est atteinte et la date limite non dépassée (sans date = pas de limite).
 * Vérifiées sur le téléphone pour prévenir tout de suite, même hors ligne ; le serveur revérifie à l'envoi.
 */
fun peutPostuler(
    statut: StatutOffre?,
    dateOuverture: LocalDate?,
    dateLimite: LocalDate?,
    aujourdhui: LocalDate = LocalDate.now()
): Boolean =
    statut == StatutOffre.OUVERTE &&
        (dateOuverture == null || !dateOuverture.isAfter(aujourdhui)) &&
        (dateLimite == null || !dateLimite.isBefore(aujourdhui))

fun Offre.peutPostuler(aujourdhui: LocalDate = LocalDate.now()): Boolean =
    peutPostuler(statut, dateOuverture, dateLimite, aujourdhui)

fun OffreDetail.peutPostuler(aujourdhui: LocalDate = LocalDate.now()): Boolean =
    peutPostuler(statut, dateOuverture, dateLimite, aujourdhui)

/** Une offre à envoyer au serveur, avec le score calculé par le juge de l'app (section 10). */
data class DemandeCandidature(val offreId: Long, val scoreCalcule: Double?)

/**
 * Offres d'un domaine pour la candidature groupée (BF17) : conditions remplies selon le juge
 * (Éligible ou Pièces manquantes), ouvertes à la candidature, et sans candidature existante.
 */
fun offresPourCandidatureGroupee(
    offres: List<OffreJugee>,
    domaine: String,
    dejaPostulees: Set<Long>,
    aujourdhui: LocalDate = LocalDate.now()
): List<OffreJugee> = offres.filter {
    it.offre.domaine.equals(domaine, ignoreCase = true) &&
        it.jugement?.eligibilite?.statut?.conditionsRemplies == true &&
        it.offre.peutPostuler(aujourdhui) &&
        it.offre.id !in dejaPostulees
}

/** Domaines pour lesquels une candidature groupée est possible (au moins une offre), triés. */
fun domainesPourCandidatureGroupee(
    offres: List<OffreJugee>,
    dejaPostulees: Set<Long>,
    aujourdhui: LocalDate = LocalDate.now()
): List<String> = offres
    .mapNotNull { it.offre.domaine }
    .distinctBy { it.lowercase() }
    .filter { offresPourCandidatureGroupee(offres, it, dejaPostulees, aujourdhui).isNotEmpty() }
    .sortedBy { it.lowercase() }

/**
 * Score envoyé avec la candidature : celui du juge. Le serveur refuse un score négatif (≥ 0) :
 * dans ce cas rare (gros malus), on n'envoie pas de score plutôt que d'en inventer un.
 */
fun scoreAEnvoyer(jugement: Jugement?): Double? = jugement?.valeurScore?.takeIf { it >= 0 }
