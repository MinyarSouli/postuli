package com.postuli.app.domain.use_cases

import com.postuli.app.domain.models.MoyennesReleve
import com.postuli.app.domain.models.arrondir2
import java.text.Normalizer
import javax.inject.Inject

/**
 * Extrait les moyennes annuelles L1, L2 et L3 du texte lu sur un relevé de notes (BF26).
 * Calcul pur (sans Flow), comme le juge : il est appelé par ScannerReleveUseCase et testé seul.
 *
 * Règles, ligne par ligne (majuscules et accents ignorés) :
 * - une année se reconnaît à « L1 », « Licence 1 », « 1ère année », « première année », « niveau 1 » (idem 2 et 3) ;
 *   une ligne qui cite UNE seule année devient l'année en cours (ex. le titre « Licence 3e année ») ;
 * - une moyenne est un nombre de 0 à 20 (virgule ou point, « /20 » accepté), pris sur une ligne qui contient
 *   « moyenne », ou sur une ligne qui cite une année et contient un nombre à virgule (tableau récapitulatif) ;
 * - les lignes de semestre (« semestre 1 », « S5 ») sont ignorées : on cherche la moyenne de l'ANNÉE ;
 * - « moyenne annuelle / générale / finale / de l'année » passe avant une simple « moyenne » (ex. d'un module) ;
 * - un O lu à la place d'un 0 entre deux chiffres est corrigé (« 13,5O » → 13,50).
 * Rien de trouvé → toutes les valeurs restent vides : aucune valeur n'est inventée.
 */
class ExtraireMoyennesUseCase @Inject constructor() {

    operator fun invoke(texte: String): MoyennesReleve {
        val trouvees = mutableMapOf<Int, Pair<Int, Double>>()   // année → (priorité, moyenne)
        var anneeCourante: Int? = null

        for (ligneBrute in texte.lines()) {
            val ligne = normaliser(ligneBrute)
            if (ligne.isBlank()) continue
            val annees = anneesCitees(ligne)
            if (annees.size == 1) anneeCourante = annees.first()
            if (SEMESTRE.containsMatchIn(ligne)) continue

            val avecMoyenne = ligne.contains("moy")
            val sansAnnees = ANNEE.fold(ligne) { reste, motif -> motif.replace(reste, " ") }
            val candidats = NOMBRE.findAll(sansAnnees).mapNotNull { resultat ->
                val texteNombre = resultat.groupValues[1]
                texteNombre.replace(',', '.').toDoubleOrNull()
                    ?.takeIf { it in 0.0..20.0 }
                    ?.let { valeur -> valeur to (texteNombre.contains(',') || texteNombre.contains('.')) }
            }.toList()

            val (annee, priorite, moyenne) = when {
                avecMoyenne && candidats.isNotEmpty() -> {
                    val annee = if (annees.size == 1) annees.first() else anneeCourante
                    val priorite = if (MOYENNE_ANNUELLE.containsMatchIn(ligne)) 2 else 1
                    Triple(annee, priorite, candidats.first().first)
                }
                annees.size == 1 && candidats.any { it.second } ->
                    Triple(annees.first(), 1, candidats.first { it.second }.first)
                else -> continue
            }
            if (annee == null) continue
            val deja = trouvees[annee]
            if (deja == null || priorite > deja.first) trouvees[annee] = priorite to arrondir2(moyenne)
        }
        return MoyennesReleve(trouvees[1]?.second, trouvees[2]?.second, trouvees[3]?.second)
    }

    private fun anneesCitees(ligne: String): Set<Int> =
        ANNEE.flatMap { motif -> motif.findAll(ligne).map { numeroAnnee(it) } }.toSet()

    /** Numéro de l'année dans un résultat de ANNEE : chiffre trouvé, ou mot « première / deuxième / troisième ». */
    private fun numeroAnnee(resultat: MatchResult): Int {
        val texte = resultat.value
        return when {
            texte.contains("prem") -> 1
            texte.contains("deux") || texte.contains("second") -> 2
            texte.contains("trois") -> 3
            else -> texte.first { it in '1'..'3' }.digitToInt()
        }
    }

    /** Minuscules, sans accents, espaces insécables remplacés, et O lu à la place d'un 0 dans un nombre corrigé. */
    private fun normaliser(texte: String): String =
        Normalizer.normalize(texte, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(' ', ' ')
            .lowercase()
            .replace(Regex("(?<=\\d[,.]\\d?)o"), "0")

    private companion object {
        val ANNEE = listOf(
            Regex("\\b(?:l|licence|niveau)\\s*([123])\\b"),
            Regex("\\b([123])\\s*(?:ere|er|re|eme|e|nde|nd)?\\s*annee\\b"),
            Regex("\\b(?:premiere|deuxieme|seconde|troisieme)\\s+annee\\b")
        )
        val SEMESTRE = Regex("\\bsemestre\\b|\\bs\\s*[1-6]\\b")
        val MOYENNE_ANNUELLE = Regex("\\b(?:annuelle|generale|finale|annee)\\b")
        /** Nombre de 1 ou 2 chiffres, décimales facultatives, « /20 » facultatif, jamais collé à d'autres chiffres. */
        val NOMBRE = Regex("(?<![\\d.,])(\\d{1,2}(?:[.,]\\d{1,3})?)(?:\\s*/\\s*20)?(?![\\d])")
    }
}
