package com.postuli.app.ui.offre_detail.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Coefficients du score tels que publiés par l'offre, écrits en clair.
 * Rien n'est calculé ici : le calcul du score est fait par le juge (phase 12).
 */
@Composable
fun FormuleScore(formule: Map<String, Any>) {
    if (formule.isEmpty()) {
        Text(
            text = "Formule non publiée.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        formule.forEach { (cle, valeur) ->
            lignes(cle, valeur).forEach { ligne ->
                Text(
                    text = "• $ligne",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private val FORMAT_NOMBRE = DecimalFormat("0.##", DecimalFormatSymbols(Locale.FRANCE))

/** Nombre sans décimales inutiles, à la française : 2 ; 0,5. */
fun nombreFr(valeur: Any?): String = when (valeur) {
    is Number -> FORMAT_NOMBRE.format(valeur.toDouble())
    else -> valeur.toString()
}

/** Une ou plusieurs lignes lisibles pour une clé de la formule. */
private fun lignes(cle: String, valeur: Any): List<String> = when (cle) {
    "moy_l1" -> listOf("Moyenne L1 × ${nombreFr(valeur)}")
    "moy_l2" -> listOf("Moyenne L2 × ${nombreFr(valeur)}")
    "moy_l3" -> listOf("Moyenne L3 × ${nombreFr(valeur)}")
    "diviseur" -> listOf("Le total est divisé par ${nombreFr(valeur)}")
    "malus_redoublement" -> listOf("Malus de ${nombreFr(valeur)} point(s) par redoublement")
    "bonus_mention" -> (valeur as? Map<*, *>)
        ?.map { (mention, bonus) -> "Bonus mention $mention : +${nombreFr(bonus)}" }
        ?: listOf("Bonus de mention : $valeur")
    else -> listOf("$cle : ${nombreFr(valeur)}")
}
