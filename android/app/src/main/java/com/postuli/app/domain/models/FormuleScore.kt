package com.postuli.app.domain.models

/**
 * Formule de score d'une offre, lue depuis son JSON (section 6.1), par exemple :
 * {"moy_l1":1,"moy_l2":1,"moy_l3":2,"diviseur":4,"bonus_mention":{"AB":0.5,"B":1},"malus_redoublement":1}
 * Score = (L1 × moy_l1 + L2 × moy_l2 + L3 × moy_l3) / diviseur + bonus_mention[mention] − malus_redoublement × redoublements.
 */
data class FormuleScore(
    val coefL1: Double,
    val coefL2: Double,
    val coefL3: Double,
    val diviseur: Double,
    /** Bonus par code de mention (P, AB, B, TB) ; vide = pas de bonus. */
    val bonusMention: Map<String, Double>,
    /** Points retirés par redoublement ; 0 = pas de malus. */
    val malusRedoublement: Double
) {
    /** Résultat de la lecture du JSON : une formule utilisable, ou la raison pour laquelle elle ne l'est pas. */
    sealed interface Lecture {
        data class Lue(val formule: FormuleScore) : Lecture
        data class Illisible(val raison: String) : Lecture
    }

    companion object {
        private val CLES_CONNUES = setOf("moy_l1", "moy_l2", "moy_l3", "diviseur", "bonus_mention", "malus_redoublement")

        /**
         * Lit la formule. Une clé inconnue rend la formule illisible : mieux vaut « score indisponible »
         * qu'un score faux calculé en ignorant une partie de la formule.
         */
        fun lire(json: Map<String, Any>): Lecture {
            if (json.isEmpty()) return Lecture.Illisible("Formule de score non publiée pour cette offre.")
            val inconnues = json.keys - CLES_CONNUES
            if (inconnues.isNotEmpty()) {
                return Lecture.Illisible("Formule non prise en charge par l'app (${inconnues.joinToString()}).")
            }
            val coefL1 = nombre(json["moy_l1"]) ?: 0.0
            val coefL2 = nombre(json["moy_l2"]) ?: 0.0
            val coefL3 = nombre(json["moy_l3"]) ?: 0.0
            if (coefL1 < 0 || coefL2 < 0 || coefL3 < 0 || coefL1 + coefL2 + coefL3 == 0.0) {
                return Lecture.Illisible("Formule incorrecte : coefficients des moyennes absents ou négatifs.")
            }
            val diviseur = nombre(json["diviseur"])
            if (diviseur == null || diviseur <= 0) {
                return Lecture.Illisible("Formule incorrecte : diviseur absent ou nul.")
            }
            val bonus = when (val brut = json["bonus_mention"]) {
                null -> emptyMap()
                is Map<*, *> -> brut.entries.associate { (cle, valeur) ->
                    (cle?.toString() ?: "") to (nombre(valeur)
                        ?: return Lecture.Illisible("Formule incorrecte : bonus de mention non numérique."))
                }
                else -> return Lecture.Illisible("Formule incorrecte : bonus de mention mal écrit.")
            }
            val malus = nombre(json["malus_redoublement"]) ?: 0.0
            if (malus < 0) return Lecture.Illisible("Formule incorrecte : malus de redoublement négatif.")
            return Lecture.Lue(FormuleScore(coefL1, coefL2, coefL3, diviseur, bonus, malus))
        }

        /** Gson lit les nombres JSON en Double ; on accepte aussi Int/Long et le texte « 1,5 ». */
        private fun nombre(valeur: Any?): Double? = when (valeur) {
            is Number -> valeur.toDouble()
            is String -> nombreDepuis(valeur)
            else -> null
        }
    }
}
