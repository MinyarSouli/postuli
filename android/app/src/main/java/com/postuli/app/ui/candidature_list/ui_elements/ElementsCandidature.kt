package com.postuli.app.ui.candidature_list.ui_elements

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.Candidature
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.joursAvantLimite
import com.postuli.app.ui.offre_list.ui_elements.Badge
import com.postuli.app.ui.offre_list.ui_elements.enFrancais
import com.postuli.app.ui.theme.PostuliCouleurs

/** Badge coloré du statut d'une candidature (BF18). */
@Composable
fun BadgeStatutCandidature(statut: StatutCandidature) {
    val (fond, texte) = when (statut) {
        StatutCandidature.A_ENVOYER -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        StatutCandidature.ENVOYEE_CONFIRMEE, StatutCandidature.ENVOYEE_DECLAREE, StatutCandidature.EN_ETUDE ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        StatutCandidature.LISTE_ATTENTE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        StatutCandidature.ACCEPTEE -> PostuliCouleurs.succes.conteneur to PostuliCouleurs.succes.surConteneur
        StatutCandidature.REFUSEE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Badge(texte = statut.libelle, couleurFond = fond, couleurTexte = texte)
}

/**
 * Avertissement BF19 : des candidatures sont encore « à envoyer » alors que la date limite approche (J − 3).
 * Les notifications sur le téléphone arrivent en phase 16 ; ici, l'avertissement est dans l'écran.
 */
@Composable
fun BandeauDateLimite(urgentes: List<Candidature>, modifier: Modifier = Modifier) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AlarmOn, contentDescription = null)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = if (urgentes.size == 1) "1 candidature à envoyer bientôt" else "${urgentes.size} candidatures à envoyer bientôt",
                    style = MaterialTheme.typography.titleSmall
                )
                urgentes.forEach { candidature ->
                    Text(
                        text = "${candidature.offreTitre} : ${echeance(candidature)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

/** « aujourd'hui », « demain », « dans 3 jours (12/07/2026) ». */
fun echeance(candidature: Candidature): String {
    val date = candidature.dateLimite ?: return "pas de date limite"
    return when (val jours = joursAvantLimite(date)) {
        null -> "pas de date limite"
        0L -> "dernier jour aujourd'hui"
        1L -> "date limite demain (${date.enFrancais()})"
        else -> if (jours < 0) "date limite dépassée (${date.enFrancais()})" else "dans $jours jours (${date.enFrancais()})"
    }
}
