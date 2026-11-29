package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.Condition
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.Etablissement
import com.postuli.app.domain.models.EstimationChances
import com.postuli.app.domain.models.NiveauChances
import com.postuli.app.domain.models.OffreDetail
import com.postuli.app.domain.models.StatutEligibilite
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** Le juge complet sur une offre semblable à l'offre FICTIVE n° 3 du jeu de données (condition sur le score). */
class JugerOffreUseCaseTest {

    private val juger = JugerOffreUseCase(CalculerScoreUseCase(), VerifierEligibiliteUseCase(), EstimerChancesUseCase())

    private val offre = OffreDetail(
        id = 3, titre = "Cycle ingénieur (fictif)", type = null, domaine = null,
        etablissement = Etablissement(1, "Établissement fictif", "Ville fictive", null),
        nbPlaces = null, dateOuverture = null, dateLimite = null, lienOfficiel = null, statut = null,
        conditions = listOf(
            Condition(1, "LICENCE_ACCEPTEE", "Licence en sciences de l'informatique", null),
            Condition(2, "REDOUBLEMENTS_MAX", "0", null),
            Condition(3, "MOYENNE_MIN", "12", "SCORE")
        ),
        piecesRequises = emptyList(),
        formuleScore = mapOf(
            "moy_l1" to 1.0, "moy_l2" to 2.0, "moy_l3" to 2.0, "diviseur" to 5.0,
            "bonus_mention" to mapOf("AB" to 0.5, "B" to 1.0, "TB" to 1.5),
            "malus_redoublement" to 1.0
        ),
        seuilAnneePrecedente = 14.5,
        misAJourLe = Instant.EPOCH
    )

    private val dossier = Dossier(
        licence = "Licence en sciences de l'informatique",
        moyL1 = 12.0, moyL2 = 13.0, moyL3 = 14.0, mention = "B", nbRedoublements = 0
    )

    @Test
    fun `score calcule d'abord puis utilise par la condition sur le score, puis les chances`() {
        val jugement = juger(offre, dossier, emptyList())
        // (12 + 13 × 2 + 14 × 2) / 5 = 13,2 ; + 1 (B) = 14,2
        assertEquals(14.2, jugement.valeurScore!!, 0.0)
        assertEquals(StatutEligibilite.ELIGIBLE, jugement.eligibilite.statut)
        // Seuil 14,5 : 14,2 est entre 13,5 et 15,5
        assertEquals(NiveauChances.MOYENNES, (jugement.chances as EstimationChances.Estimee).niveau)
    }

    @Test
    fun `un redoublement rend non eligible et supprime l'estimation`() {
        val jugement = juger(offre, dossier.copy(nbRedoublements = 1), emptyList())
        assertEquals(StatutEligibilite.NON_ELIGIBLE, jugement.eligibilite.statut)
        assertEquals(true, jugement.chances is EstimationChances.Indisponible)
    }
}
