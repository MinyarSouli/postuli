package com.postuli.app.ui.offre_detail.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.CibleCondition
import com.postuli.app.domain.models.Condition
import com.postuli.app.domain.models.TypeCondition

/**
 * Conditions d'admission, regroupées et écrites en phrases.
 * Plusieurs lignes du même type (et de la même cible) = une valeur parmi plusieurs : on les relie par « ou »
 * (règle de lecture du contrat d'API). Affiché seulement quand le juge ne peut pas encore travailler
 * (dossier pas encore sur le téléphone) ; sinon la section « Mon éligibilité » montre chaque condition vérifiée.
 */
@Composable
fun ConditionsOffre(conditions: List<Condition>) {
    if (conditions.isEmpty()) {
        Text(
            text = "Aucune condition particulière publiée.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        conditions
            .groupBy { it.type to it.cible }
            .forEach { (cle, groupe) ->
                val (type, cible) = cle
                LigneCondition(phrase(type, cible, groupe.map { it.valeur }))
            }
    }
}

@Composable
private fun LigneCondition(texte: String) {
    Row {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = texte,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Une phrase par groupe de conditions, ex. « Moyenne minimale : 12 en L3 » (code inconnu : affiché tel quel). */
private fun phrase(type: String, cible: String?, valeurs: List<String>): String =
    TypeCondition.depuis(type)?.phrase(CibleCondition.depuis(cible), valeurs)
        ?: "$type : ${valeurs.joinToString(" ou ")}"
