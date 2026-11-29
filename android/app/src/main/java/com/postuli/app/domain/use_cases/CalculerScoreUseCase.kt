package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.FormuleScore
import com.postuli.app.domain.models.ResultatScore
import com.postuli.app.domain.models.arrondir2
import com.postuli.app.domain.models.enFrancais
import javax.inject.Inject

/**
 * Calcule le score de l'étudiante pour une offre (BF13), avec la formule JSON de l'offre :
 * (L1 × c1 + L2 × c2 + L3 × c3) / diviseur, PUIS + bonus de mention − malus × redoublements (section 10),
 * arrondi à 2 décimales.
 * Calcul pur et immédiat (pas de réseau, pas de base) : il renvoie le résultat directement, sans Flow,
 * et il est appelé par GetOffresUseCase et GetOffreDetailUseCase (voir JugerOffreUseCase).
 */
class CalculerScoreUseCase @Inject constructor() {

    operator fun invoke(formuleJson: Map<String, Any>, dossier: Dossier): ResultatScore {
        val formule = when (val lecture = FormuleScore.lire(formuleJson)) {
            is FormuleScore.Lecture.Lue -> lecture.formule
            is FormuleScore.Lecture.Illisible -> return ResultatScore.Indisponible(lecture.raison)
        }

        // Une moyenne n'est nécessaire que si son coefficient n'est pas nul
        val manquants = mutableListOf<String>()
        val moyennes = listOf(
            Triple("L1", formule.coefL1, dossier.moyL1),
            Triple("L2", formule.coefL2, dossier.moyL2),
            Triple("L3", formule.coefL3, dossier.moyL3)
        ).filter { (_, coef, _) -> coef > 0 }
        moyennes.filter { it.third == null }.forEach { manquants += "moyenne ${it.first}" }
        val avecBonus = formule.bonusMention.isNotEmpty()
        val mention = dossier.mention?.trim()?.ifBlank { null }
        if (avecBonus && mention == null) manquants += "mention"
        val avecMalus = formule.malusRedoublement > 0
        if (avecMalus && dossier.nbRedoublements == null) manquants += "nombre de redoublements"
        if (manquants.isNotEmpty()) {
            return ResultatScore.Indisponible("À compléter dans ton dossier : ${manquants.joinToString(", ")}.")
        }

        val somme = moyennes.sumOf { (_, coef, moyenne) -> coef * (moyenne ?: 0.0) }
        val base = somme / formule.diviseur
        // Une mention absente de la formule (ex. « P ») ne donne pas de bonus
        val bonus = if (avecBonus) {
            formule.bonusMention.entries.firstOrNull { it.key.equals(mention, ignoreCase = true) }?.value ?: 0.0
        } else {
            0.0
        }
        val redoublements = dossier.nbRedoublements ?: 0
        val malus = formule.malusRedoublement * redoublements
        val valeur = arrondir2(base + bonus - malus)

        val detail = buildString {
            append("(")
            append(moyennes.joinToString(" + ") { (_, coef, moyenne) -> "${enFrancais(moyenne ?: 0.0)} × ${enFrancais(coef)}" })
            append(") ÷ ${enFrancais(formule.diviseur)} = ${enFrancais(arrondir2(base))}")
            if (avecBonus) append(" ; + ${enFrancais(bonus)} (mention $mention)")
            if (avecMalus) append(" ; − ${enFrancais(formule.malusRedoublement)} × $redoublements redoublement(s)")
            if (avecBonus || avecMalus) append(" ; = ${enFrancais(valeur)}")
        }
        return ResultatScore.Calcule(valeur, detail)
    }
}
