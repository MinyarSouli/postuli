package com.postuli.app.domain.models

/**
 * Types de condition d'admission (codes de l'API). Plusieurs lignes du même type = une valeur acceptée
 * parmi plusieurs (section 10 du cahier des charges).
 */
enum class TypeCondition {
    LICENCE_ACCEPTEE,
    PARCOURS_ACCEPTE,
    ANNEE_MIN,
    REDOUBLEMENTS_MAX,
    MOYENNE_MIN;

    /** La condition écrite en phrase, ex. « Moyenne minimale : 12 en L3 ». */
    fun phrase(cible: CibleCondition?, valeurs: List<String>): String {
        val liste = valeurs.joinToString(" ou ")
        return when (this) {
            LICENCE_ACCEPTEE -> "Licence acceptée : $liste"
            PARCOURS_ACCEPTE -> "Parcours accepté : $liste"
            ANNEE_MIN -> "Diplôme obtenu en $liste ou après"
            REDOUBLEMENTS_MAX -> "Redoublements : $liste au maximum"
            MOYENNE_MIN -> "Moyenne minimale : $liste ${cible?.libelle.orEmpty()}".trimEnd()
        }
    }

    companion object {
        fun depuis(code: String?): TypeCondition? = entries.firstOrNull { it.name == code }
    }
}

/** Moyenne visée par une condition MOYENNE_MIN (section 10). */
enum class CibleCondition(val libelle: String) {
    MOY_L1("en L1"),
    MOY_L2("en L2"),
    MOY_L3("en L3"),
    /** (L1 + L2 + L3) / 3 */
    MOY_GENERALE("de moyenne générale"),
    /** Le score calculé avec la formule de l'offre. */
    SCORE("de score");

    companion object {
        fun depuis(code: String?): CibleCondition? = entries.firstOrNull { it.name == code }
    }
}
