package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.CibleCondition
import com.postuli.app.domain.models.Condition
import com.postuli.app.domain.models.Document
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.OffreDetail
import com.postuli.app.domain.models.ResultatEligibilite
import com.postuli.app.domain.models.ResultatScore
import com.postuli.app.domain.models.ResultatVerification
import com.postuli.app.domain.models.StatutEligibilite
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.TypeCondition
import com.postuli.app.domain.models.TypeDocument
import com.postuli.app.domain.models.VerificationCondition
import com.postuli.app.domain.models.arrondir2
import com.postuli.app.domain.models.enFrancais
import com.postuli.app.domain.models.moyenneGenerale
import com.postuli.app.domain.models.nombreDepuis
import java.text.Normalizer
import javax.inject.Inject

/**
 * Vérifie chaque condition d'admission de l'offre avec le dossier (BF12), selon la section 10 :
 * - plusieurs lignes du même type (et de la même cible) = une valeur parmi plusieurs suffit ;
 * - MOYENNE_MIN s'applique à sa cible (MOY_L1, MOY_L2, MOY_L3, MOY_GENERALE ou SCORE).
 * Statut, par priorité : une condition non remplie → NON_ELIGIBLE ; une condition impossible à vérifier
 * → A_COMPLETER ; une pièce demandée manquante → PIECES_MANQUANTES ; sinon ELIGIBLE.
 * Calcul pur (sans Flow), comme CalculerScoreUseCase.
 */
class VerifierEligibiliteUseCase @Inject constructor() {

    operator fun invoke(
        offre: OffreDetail,
        dossier: Dossier,
        documents: List<Document>,
        score: ResultatScore
    ): ResultatEligibilite {
        val verifications = offre.conditions
            .groupBy { it.type to it.cible }
            .map { (cle, groupe) -> verifier(cle.first, cle.second, groupe, dossier, score) }

        // Une pièce refusée par le serveur ne compte pas comme fournie
        val fournies = documents.filter { it.syncStatus != SyncStatus.FAILED }.map { it.type }.toSet()
        val piecesManquantes = offre.piecesRequises
            .mapNotNull { TypeDocument.depuis(it) }
            .distinct()
            .filter { it !in fournies }

        val statut = when {
            verifications.any { it.resultat == ResultatVerification.NON_REMPLIE } -> StatutEligibilite.NON_ELIGIBLE
            verifications.any { it.resultat == ResultatVerification.INCONNUE } -> StatutEligibilite.A_COMPLETER
            piecesManquantes.isNotEmpty() -> StatutEligibilite.PIECES_MANQUANTES
            else -> StatutEligibilite.ELIGIBLE
        }
        return ResultatEligibilite(statut, verifications, piecesManquantes)
    }

    private fun verifier(
        codeType: String,
        codeCible: String?,
        groupe: List<Condition>,
        dossier: Dossier,
        score: ResultatScore
    ): VerificationCondition {
        val valeurs = groupe.map { it.valeur }
        val type = TypeCondition.depuis(codeType)
            ?: return inconnue("$codeType : ${valeurs.joinToString(" ou ")}", "Condition non reconnue par l'app : vérifie-la sur l'appel officiel.")
        val cible = CibleCondition.depuis(codeCible)
        val phrase = type.phrase(cible, valeurs)

        return when (type) {
            TypeCondition.LICENCE_ACCEPTEE -> verifierTexte(phrase, "ta licence", feminin = true, dossier.licence, valeurs)
            TypeCondition.PARCOURS_ACCEPTE -> verifierTexte(phrase, "ton parcours", feminin = false, dossier.parcours, valeurs)

            TypeCondition.ANNEE_MIN -> {
                // Plusieurs années acceptées : la plus ancienne suffit
                val anneeMin = valeurs.mapNotNull { it.trim().toIntOrNull() }.minOrNull()
                    ?: return inconnue(phrase, "Année minimale illisible : vérifie-la sur l'appel officiel.")
                val annee = dossier.anneeObtention
                    ?: return inconnue(phrase, "Renseigne ton année d'obtention de la licence.")
                if (annee >= anneeMin) {
                    remplie(phrase, "Licence obtenue en $annee : c'est accepté (à partir de $anneeMin).")
                } else {
                    nonRemplie(phrase, "Licence obtenue en $annee : il faut l'avoir obtenue en $anneeMin ou après.")
                }
            }

            TypeCondition.REDOUBLEMENTS_MAX -> {
                val maximum = valeurs.mapNotNull { it.trim().toIntOrNull() }.maxOrNull()
                    ?: return inconnue(phrase, "Nombre maximal illisible : vérifie-le sur l'appel officiel.")
                val nombre = dossier.nbRedoublements
                    ?: return inconnue(phrase, "Renseigne ton nombre de redoublements.")
                if (nombre <= maximum) {
                    remplie(phrase, "$nombre redoublement(s) : c'est accepté ($maximum au maximum).")
                } else {
                    nonRemplie(phrase, "$nombre redoublement(s) : $maximum au maximum sont acceptés.")
                }
            }

            TypeCondition.MOYENNE_MIN -> {
                // Plusieurs minimums pour la même cible : le plus bas suffit
                val minimum = valeurs.mapNotNull { nombreDepuis(it) }.minOrNull()
                    ?: return inconnue(phrase, "Moyenne minimale illisible : vérifie-la sur l'appel officiel.")
                val (nom, valeur) = when (cible) {
                    CibleCondition.MOY_L1 -> "moyenne L1" to dossier.moyL1
                    CibleCondition.MOY_L2 -> "moyenne L2" to dossier.moyL2
                    CibleCondition.MOY_L3 -> "moyenne L3" to dossier.moyL3
                    CibleCondition.MOY_GENERALE -> "moyenne générale" to dossier.moyenneGenerale()
                    CibleCondition.SCORE -> "score" to (score as? ResultatScore.Calcule)?.valeur
                    null -> return inconnue(phrase, "Moyenne visée non précisée : vérifie sur l'appel officiel.")
                }
                if (valeur == null) {
                    val aide = when (cible) {
                        CibleCondition.SCORE -> (score as? ResultatScore.Indisponible)?.raison ?: "Score indisponible."
                        CibleCondition.MOY_GENERALE -> "Renseigne tes moyennes L1, L2 et L3."
                        else -> "Renseigne ta $nom."
                    }
                    return inconnue(phrase, aide)
                }
                val arrondie = arrondir2(valeur)
                val sujet = if (cible == CibleCondition.SCORE) "Ton score" else "Ta $nom"
                val inferieur = if (cible == CibleCondition.SCORE) "inférieur" else "inférieure"
                if (arrondie >= minimum) {
                    remplie(phrase, "$sujet (${enFrancais(arrondie)}) atteint le minimum de ${enFrancais(minimum)}.")
                } else {
                    nonRemplie(phrase, "$sujet (${enFrancais(arrondie)}) est $inferieur au minimum de ${enFrancais(minimum)}.")
                }
            }
        }
    }

    /** Licence ou parcours : il suffit qu'une des valeurs acceptées corresponde (majuscules, accents, espaces ignorés). */
    private fun verifierTexte(
        phrase: String,
        nom: String,
        feminin: Boolean,
        saisie: String?,
        acceptees: List<String>
    ): VerificationCondition {
        val valeur = saisie?.trim()?.ifBlank { null } ?: return inconnue(phrase, "Renseigne $nom dans ton dossier.")
        val sujet = nom.replaceFirstChar(Char::uppercase)
        val normalisee = normaliser(valeur)
        return if (acceptees.any { normaliser(it) == normalisee }) {
            remplie(phrase, "$sujet « $valeur » est ${if (feminin) "acceptée" else "accepté"}.")
        } else {
            nonRemplie(phrase, "$sujet « $valeur » n'est pas dans la liste : ${acceptees.joinToString(" ou ")}.")
        }
    }

    /** « Licence en Sciences de l’Informatique » et « licence en sciences de l'informatique » deviennent égales. */
    private fun normaliser(texte: String): String =
        Normalizer.normalize(texte, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('’', '\'')
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun remplie(condition: String, explication: String) =
        VerificationCondition(condition, ResultatVerification.REMPLIE, explication)

    private fun nonRemplie(condition: String, explication: String) =
        VerificationCondition(condition, ResultatVerification.NON_REMPLIE, explication)

    private fun inconnue(condition: String, explication: String) =
        VerificationCondition(condition, ResultatVerification.INCONNUE, explication)
}
