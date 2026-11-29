package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.EstimationChances
import com.postuli.app.domain.models.NiveauChances
import com.postuli.app.domain.models.ResultatScore
import com.postuli.app.domain.models.StatutEligibilite
import com.postuli.app.domain.models.arrondir2
import javax.inject.Inject

/**
 * Estime les chances (BF14), seulement avec une donnée réelle : le seuil de l'année précédente.
 * fortes : score ≥ seuil + 1 ; moyennes : seuil − 1 ≤ score < seuil + 1 ; faibles : score < seuil − 1.
 * Sans seuil, sans score, ou si l'offre n'est pas accessible : « estimation indisponible » (aucune invention).
 * Calcul pur (sans Flow), comme CalculerScoreUseCase.
 */
class EstimerChancesUseCase @Inject constructor() {

    operator fun invoke(score: ResultatScore, seuil: Double?, statut: StatutEligibilite): EstimationChances {
        if (statut == StatutEligibilite.NON_ELIGIBLE) {
            return EstimationChances.Indisponible("Estimation indisponible : tu ne remplis pas les conditions.")
        }
        if (seuil == null) {
            return EstimationChances.Indisponible("Estimation indisponible : le seuil de l'année précédente est inconnu.")
        }
        val valeur = (score as? ResultatScore.Calcule)?.valeur
            ?: return EstimationChances.Indisponible("Estimation indisponible : le score ne peut pas être calculé.")

        val niveau = when {
            valeur >= arrondir2(seuil + 1) -> NiveauChances.FORTES
            valeur >= arrondir2(seuil - 1) -> NiveauChances.MOYENNES
            else -> NiveauChances.FAIBLES
        }
        return EstimationChances.Estimee(niveau, seuil, valeur)
    }
}
