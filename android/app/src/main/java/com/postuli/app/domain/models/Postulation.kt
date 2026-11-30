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

/**
 * Une offre à envoyer au serveur, avec le score et le verdict du juge de l'app (section 10).
 * Le verdict décide de l'envoi automatique au faux site : seulement s'il vaut ELIGIBLE (correctif 03).
 */
data class DemandeCandidature(
    val offreId: Long,
    val scoreCalcule: Double?,
    val eligibilite: StatutEligibilite? = null
)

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

/** Le bouton « Postuler » est désactivé quand le juge dit « Non éligible » (correctif 03). */
fun postulationInterdite(jugement: Jugement?): Boolean =
    jugement?.eligibilite?.statut == StatutEligibilite.NON_ELIGIBLE

/**
 * Pourquoi la candidature sera (ou ne sera pas) envoyée automatiquement au site de démonstration.
 * Seul « Éligible » déclenche l'envoi ; sinon la candidature reste « À envoyer » et la phrase dit ce qui bloque :
 * pièce manquante, dossier incomplet ou condition non remplie. Les vrais sites ne reçoivent jamais d'envoi
 * automatique (pré-remplissage seulement).
 */
fun explicationEnvoiAutomatique(jugement: Jugement?): String {
    val eligibilite = jugement?.eligibilite
        ?: return "Pas d'envoi automatique : ton dossier n'est pas encore sur le téléphone pour vérifier ton éligibilité."
    return when (eligibilite.statut) {
        StatutEligibilite.ELIGIBLE ->
            "Tu es éligible : sur le site de démonstration, ta candidature est envoyée automatiquement. " +
                "Sur un vrai site, tu l'envoies toi-même avec le formulaire pré-rempli."
        StatutEligibilite.PIECES_MANQUANTES ->
            "Pas d'envoi automatique : pièce manquante (" +
                eligibilite.piecesManquantes.joinToString(", ") { it.libelle } +
                "). Ajoute-la dans ton dossier, puis envoie ta candidature."
        StatutEligibilite.A_COMPLETER ->
            "Pas d'envoi automatique : ton dossier est incomplet pour vérifier " +
                eligibilite.verifications.filter { it.resultat == ResultatVerification.INCONNUE }
                    .joinToString(" ; ") { it.condition }
                    .ifBlank { "toutes les conditions" } +
                ". Complète-le, puis envoie ta candidature."
        StatutEligibilite.NON_ELIGIBLE ->
            "Tu ne peux pas postuler : condition non remplie. " + eligibilite.raisons.joinToString(" ")
    }
}

/**
 * Score envoyé avec la candidature : celui du juge. Le serveur refuse un score négatif (≥ 0) :
 * dans ce cas rare (gros malus), on n'envoie pas de score plutôt que d'en inventer un.
 */
fun scoreAEnvoyer(jugement: Jugement?): Double? = jugement?.valeurScore?.takeIf { it >= 0 }
