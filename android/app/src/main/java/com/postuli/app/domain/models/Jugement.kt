package com.postuli.app.domain.models

/** Résultats du juge (section 2.4 du cahier des charges) : éligibilité, score et chances. */

/** Les quatre réponses possibles de BF12. */
enum class StatutEligibilite(val libelle: String) {
    ELIGIBLE("Éligible"),
    NON_ELIGIBLE("Non éligible"),
    /** Une donnée du dossier manque pour vérifier une condition. */
    A_COMPLETER("À compléter"),
    /** Toutes les conditions sont remplies, mais une pièce demandée manque. */
    PIECES_MANQUANTES("Pièces manquantes");

    /** Vrai si les conditions d'admission sont remplies (c'est le cas des offres classées par score, BF15). */
    val conditionsRemplies: Boolean get() = this == ELIGIBLE || this == PIECES_MANQUANTES
}

enum class ResultatVerification {
    REMPLIE,
    NON_REMPLIE,
    /** Impossible à vérifier : donnée du dossier manquante, ou condition inconnue de l'app. */
    INCONNUE
}

/** Vérification d'un groupe de conditions du même type, ex. « Licence acceptée : A ou B » → remplie. */
data class VerificationCondition(
    val condition: String,
    val resultat: ResultatVerification,
    /** Phrase pour l'étudiante, ex. « Ta moyenne L3 (11,5) est inférieure à 12. » */
    val explication: String
)

data class ResultatEligibilite(
    val statut: StatutEligibilite,
    val verifications: List<VerificationCondition>,
    val piecesManquantes: List<TypeDocument>
) {
    /** Raisons d'un refus (BF12 : « Non éligible, avec la raison »). */
    val raisons: List<String>
        get() = verifications.filter { it.resultat == ResultatVerification.NON_REMPLIE }.map { it.explication }
}

/** Score (BF13) : calculé, avec le détail du calcul, ou indisponible, avec la raison. */
sealed interface ResultatScore {
    data class Calcule(val valeur: Double, val detail: String) : ResultatScore
    data class Indisponible(val raison: String) : ResultatScore
}

/** Niveaux de BF14 : fortes ≥ seuil + 1 ; moyennes entre seuil − 1 et seuil + 1 ; faibles < seuil − 1. */
enum class NiveauChances(val libelle: String) {
    FORTES("Chances fortes"),
    MOYENNES("Chances moyennes"),
    FAIBLES("Chances faibles")
}

sealed interface EstimationChances {
    data class Estimee(val niveau: NiveauChances, val seuil: Double, val score: Double) : EstimationChances
    data class Indisponible(val raison: String) : EstimationChances
}

/** Le verdict complet du juge pour une offre et le dossier de l'étudiante. */
data class Jugement(
    val eligibilite: ResultatEligibilite,
    val score: ResultatScore,
    val chances: EstimationChances
) {
    /** Valeur du score si elle est calculée (envoyée avec la candidature en phase 13). */
    val valeurScore: Double? get() = (score as? ResultatScore.Calcule)?.valeur
}

/** Une offre de la liste avec son jugement ; null tant que le dossier ou le détail de l'offre manque. */
data class OffreJugee(
    val offre: Offre,
    val jugement: Jugement?
)

/** Le détail d'une offre avec son jugement (null si le dossier n'est pas encore téléchargé). */
data class OffreDetailJugee(
    val offreDetail: OffreDetail,
    val jugement: Jugement?
)
