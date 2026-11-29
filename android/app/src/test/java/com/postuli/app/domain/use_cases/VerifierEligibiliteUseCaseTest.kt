package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.Condition
import com.postuli.app.domain.models.Document
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.Etablissement
import com.postuli.app.domain.models.OffreDetail
import com.postuli.app.domain.models.ResultatEligibilite
import com.postuli.app.domain.models.ResultatScore
import com.postuli.app.domain.models.ResultatVerification
import com.postuli.app.domain.models.StatutEligibilite
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.TypeDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * Éligibilité (BF12, section 10) : une valeur parmi plusieurs suffit ; MOYENNE_MIN selon sa cible ;
 * priorité Non éligible > À compléter > Pièces manquantes > Éligible. Offres et dossier FICTIFS.
 */
class VerifierEligibiliteUseCaseTest {

    private val verifier = VerifierEligibiliteUseCase()

    private val dossier = Dossier(
        licence = "Licence en sciences de l'informatique",
        parcours = "Business intelligence",
        moyL1 = 12.0,
        moyL2 = 13.0,
        moyL3 = 14.0,
        nbRedoublements = 1,
        anneeObtention = 2025
    )

    private val scoreCalcule = ResultatScore.Calcule(12.0, "calcul de test")

    private fun condition(type: String, valeur: String, cible: String? = null) = Condition(0, type, valeur, cible)

    private fun offre(conditions: List<Condition>, pieces: List<String> = emptyList()) = OffreDetail(
        id = 1, titre = "Offre de test (fictive)", type = null, domaine = null,
        etablissement = Etablissement(1, "Établissement fictif", "Ville fictive", null),
        nbPlaces = null, dateOuverture = null, dateLimite = null, lienOfficiel = null, statut = null,
        conditions = conditions, piecesRequises = pieces, formuleScore = emptyMap(), seuilAnneePrecedente = null,
        misAJourLe = Instant.EPOCH
    )

    private fun piece(type: TypeDocument, statut: SyncStatus = SyncStatus.SYNCED) =
        Document(type, "fichier-fictif.pdf", 1000, statut, null, null, surLeTelephone = true)

    private fun juger(
        conditions: List<Condition>,
        d: Dossier = dossier,
        pieces: List<String> = emptyList(),
        documents: List<Document> = emptyList(),
        score: ResultatScore = scoreCalcule
    ): ResultatEligibilite = verifier(offre(conditions, pieces), d, documents, score)

    private fun ResultatEligibilite.seul(): ResultatVerification = verifications.single().resultat

    // --- Cas général ---

    @Test
    fun `aucune condition et aucune piece demandee - eligible`() {
        val resultat = juger(emptyList())
        assertEquals(StatutEligibilite.ELIGIBLE, resultat.statut)
        assertTrue(resultat.verifications.isEmpty())
    }

    // --- Licence et parcours : une valeur parmi plusieurs ---

    @Test
    fun `licence - il suffit d'une des valeurs acceptees`() {
        val resultat = juger(
            listOf(
                condition("LICENCE_ACCEPTEE", "Licence en informatique de gestion"),
                condition("LICENCE_ACCEPTEE", "Licence en sciences de l'informatique")
            )
        )
        // Deux lignes du même type = UNE seule vérification
        assertEquals(1, resultat.verifications.size)
        assertEquals(ResultatVerification.REMPLIE, resultat.seul())
        assertEquals(StatutEligibilite.ELIGIBLE, resultat.statut)
    }

    @Test
    fun `licence - majuscules, accents, apostrophe et espaces sont ignores`() {
        val saisie = dossier.copy(licence = "  LICENCE en Sciences   de l’Informatique ")
        val resultat = juger(listOf(condition("LICENCE_ACCEPTEE", "Licence en sciences de l'informatique")), saisie)
        assertEquals(ResultatVerification.REMPLIE, resultat.seul())
        val accents = dossier.copy(licence = "Licence en genie logiciel")
        assertEquals(
            ResultatVerification.REMPLIE,
            juger(listOf(condition("LICENCE_ACCEPTEE", "Licence en génie logiciel")), accents).seul()
        )
    }

    @Test
    fun `licence non acceptee - non eligible, la raison cite les licences acceptees`() {
        val resultat = juger(listOf(condition("LICENCE_ACCEPTEE", "Licence en gestion")))
        assertEquals(StatutEligibilite.NON_ELIGIBLE, resultat.statut)
        assertTrue(resultat.raisons.single().contains("Licence en gestion"))
    }

    @Test
    fun `licence non renseignee - a completer`() {
        val resultat = juger(listOf(condition("LICENCE_ACCEPTEE", "Licence en gestion")), dossier.copy(licence = null))
        assertEquals(StatutEligibilite.A_COMPLETER, resultat.statut)
    }

    @Test
    fun `parcours - meme regle que la licence`() {
        val conditions = listOf(
            condition("PARCOURS_ACCEPTE", "Développement des systèmes d'information"),
            condition("PARCOURS_ACCEPTE", "Business intelligence")
        )
        assertEquals(ResultatVerification.REMPLIE, juger(conditions).seul())
        assertEquals(
            ResultatVerification.NON_REMPLIE,
            juger(conditions, dossier.copy(parcours = "Réseaux")).seul()
        )
    }

    // --- Année minimale et redoublements : cas limites ---

    @Test
    fun `annee minimale - egale acceptee, plus ancienne refusee`() {
        val conditions = listOf(condition("ANNEE_MIN", "2025"))
        assertEquals(ResultatVerification.REMPLIE, juger(conditions).seul())
        assertEquals(ResultatVerification.NON_REMPLIE, juger(conditions, dossier.copy(anneeObtention = 2024)).seul())
        assertEquals(ResultatVerification.INCONNUE, juger(conditions, dossier.copy(anneeObtention = null)).seul())
    }

    @Test
    fun `redoublements maximum - egal accepte, au-dessus refuse`() {
        val conditions = listOf(condition("REDOUBLEMENTS_MAX", "1"))
        assertEquals(ResultatVerification.REMPLIE, juger(conditions).seul())
        assertEquals(ResultatVerification.NON_REMPLIE, juger(conditions, dossier.copy(nbRedoublements = 2)).seul())
        assertEquals(ResultatVerification.INCONNUE, juger(conditions, dossier.copy(nbRedoublements = null)).seul())
    }

    // --- MOYENNE_MIN selon sa cible ---

    @Test
    fun `moyenne minimale en L1, L2 et L3 - egale acceptee, juste en dessous refusee`() {
        assertEquals(ResultatVerification.REMPLIE, juger(listOf(condition("MOYENNE_MIN", "12", "MOY_L1"))).seul())
        assertEquals(ResultatVerification.REMPLIE, juger(listOf(condition("MOYENNE_MIN", "13", "MOY_L2"))).seul())
        assertEquals(ResultatVerification.REMPLIE, juger(listOf(condition("MOYENNE_MIN", "14", "MOY_L3"))).seul())
        assertEquals(ResultatVerification.NON_REMPLIE, juger(listOf(condition("MOYENNE_MIN", "14.01", "MOY_L3"))).seul())
    }

    @Test
    fun `moyenne minimale - valeur avec une virgule acceptee`() {
        assertEquals(ResultatVerification.NON_REMPLIE, juger(listOf(condition("MOYENNE_MIN", "14,5", "MOY_L3"))).seul())
    }

    @Test
    fun `moyenne generale = (L1 + L2 + L3) divise par 3`() {
        // (12 + 13 + 14) / 3 = 13
        assertEquals(ResultatVerification.REMPLIE, juger(listOf(condition("MOYENNE_MIN", "13", "MOY_GENERALE"))).seul())
        assertEquals(ResultatVerification.NON_REMPLIE, juger(listOf(condition("MOYENNE_MIN", "13.5", "MOY_GENERALE"))).seul())
        assertEquals(
            ResultatVerification.INCONNUE,
            juger(listOf(condition("MOYENNE_MIN", "13", "MOY_GENERALE")), dossier.copy(moyL2 = null)).seul()
        )
    }

    @Test
    fun `cible SCORE - compare le score calcule, inconnue si le score est indisponible`() {
        val conditions = listOf(condition("MOYENNE_MIN", "12", "SCORE"))
        assertEquals(ResultatVerification.REMPLIE, juger(conditions).seul())
        assertEquals(ResultatVerification.NON_REMPLIE, juger(conditions, score = ResultatScore.Calcule(11.99, "")).seul())
        val sansScore = juger(conditions, score = ResultatScore.Indisponible("À compléter : moyenne L3."))
        assertEquals(ResultatVerification.INCONNUE, sansScore.seul())
        assertTrue(sansScore.verifications.single().explication.contains("moyenne L3"))
    }

    @Test
    fun `moyenne arrondie a 2 decimales avant la comparaison`() {
        // 11,999 s'arrondit à 12,00 : le minimum de 12 est atteint
        val resultat = juger(listOf(condition("MOYENNE_MIN", "12", "MOY_L3")), dossier.copy(moyL3 = 11.999))
        assertEquals(ResultatVerification.REMPLIE, resultat.seul())
    }

    @Test
    fun `deux minimums pour la meme cible - le plus bas suffit`() {
        val conditions = listOf(condition("MOYENNE_MIN", "15", "MOY_L3"), condition("MOYENNE_MIN", "14", "MOY_L3"))
        assertEquals(ResultatVerification.REMPLIE, juger(conditions).seul())
    }

    @Test
    fun `deux cibles differentes - deux verifications independantes`() {
        val resultat = juger(listOf(condition("MOYENNE_MIN", "10", "MOY_L1"), condition("MOYENNE_MIN", "15", "MOY_L3")))
        assertEquals(2, resultat.verifications.size)
        assertEquals(StatutEligibilite.NON_ELIGIBLE, resultat.statut)
    }

    @Test
    fun `type de condition inconnu - a completer, jamais eligible par defaut`() {
        val resultat = juger(listOf(condition("AGE_MAX", "25")))
        assertEquals(StatutEligibilite.A_COMPLETER, resultat.statut)
    }

    // --- Pièces et priorités ---

    @Test
    fun `conditions remplies mais piece manquante ou refusee - pieces manquantes`() {
        val resultat = juger(
            conditions = listOf(condition("REDOUBLEMENTS_MAX", "1")),
            pieces = listOf("CIN", "RELEVE_L3", "CV"),
            documents = listOf(piece(TypeDocument.CIN), piece(TypeDocument.CV, SyncStatus.FAILED))
        )
        assertEquals(StatutEligibilite.PIECES_MANQUANTES, resultat.statut)
        assertEquals(listOf(TypeDocument.RELEVE_L3, TypeDocument.CV), resultat.piecesManquantes)
    }

    @Test
    fun `piece en attente d'envoi - comptee comme fournie`() {
        val resultat = juger(emptyList(), pieces = listOf("CIN"), documents = listOf(piece(TypeDocument.CIN, SyncStatus.PENDING)))
        assertEquals(StatutEligibilite.ELIGIBLE, resultat.statut)
    }

    @Test
    fun `priorite - une condition non remplie l'emporte sur une donnee manquante`() {
        val resultat = juger(
            listOf(condition("REDOUBLEMENTS_MAX", "0"), condition("ANNEE_MIN", "2024")),
            dossier.copy(anneeObtention = null)
        )
        assertEquals(StatutEligibilite.NON_ELIGIBLE, resultat.statut)
    }

    @Test
    fun `priorite - une donnee manquante l'emporte sur une piece manquante`() {
        val resultat = juger(listOf(condition("ANNEE_MIN", "2024")), dossier.copy(anneeObtention = null), pieces = listOf("CIN"))
        assertEquals(StatutEligibilite.A_COMPLETER, resultat.statut)
    }
}
