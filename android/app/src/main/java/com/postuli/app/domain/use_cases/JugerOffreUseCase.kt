package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.Document
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.Jugement
import com.postuli.app.domain.models.OffreDetail
import javax.inject.Inject

/**
 * Le « juge » complet pour une offre : score d'abord (une condition MOYENNE_MIN peut viser le SCORE),
 * puis éligibilité, puis chances. Calcul pur, fait sur le téléphone, donc aussi hors ligne (section 10).
 */
class JugerOffreUseCase @Inject constructor(
    private val calculerScore: CalculerScoreUseCase,
    private val verifierEligibilite: VerifierEligibiliteUseCase,
    private val estimerChances: EstimerChancesUseCase
) {
    operator fun invoke(offre: OffreDetail, dossier: Dossier, documents: List<Document>): Jugement {
        val score = calculerScore(offre.formuleScore, dossier)
        val eligibilite = verifierEligibilite(offre, dossier, documents, score)
        val chances = estimerChances(score, offre.seuilAnneePrecedente, eligibilite.statut)
        return Jugement(eligibilite, score, chances)
    }
}
