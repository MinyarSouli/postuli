package com.postuli.app.ui.offre_list.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.EstimationChances
import com.postuli.app.domain.models.Offre
import com.postuli.app.domain.models.OffreJugee
import com.postuli.app.ui.BadgeChances
import com.postuli.app.ui.BadgeEcheance
import com.postuli.app.ui.BadgeEligibilite
import com.postuli.app.ui.BadgeScore
import com.postuli.app.ui.BadgeStatut
import com.postuli.app.ui.enFrancais

/**
 * Carte d'une offre dans la liste (comme CoinListItem dans Crypto), avec le verdict du juge :
 * éligibilité, score et chances (ou une invitation à ouvrir l'offre si elle n'a pas encore été jugée).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OffreListItem(
    offreJugee: OffreJugee,
    onItemClick: (Offre) -> Unit
) {
    val offre = offreJugee.offre
    Card(
        onClick = { onItemClick(offre) },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BadgeStatut(offre.statut)
                BadgeEcheance(offre.dateLimite)
            }
            Spacer(modifier = Modifier.height(10.dp))
            offre.type?.let {
                Text(
                    text = it.libelle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = offre.titre,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            LigneIcone(
                icone = Icons.Outlined.LocationOn,
                texte = "${offre.etablissement.nom} · ${offre.etablissement.ville}"
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LigneIcone(
                    icone = Icons.Outlined.Event,
                    texte = offre.dateLimite?.let { "Jusqu'au ${it.enFrancais()}" } ?: "Date limite non précisée"
                )
                offre.nbPlaces?.let {
                    LigneIcone(icone = Icons.Outlined.Groups, texte = "$it places")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            val jugement = offreJugee.jugement
            if (jugement == null) {
                LigneIcone(icone = Icons.Outlined.Gavel, texte = "Éligibilité : ouvre l'offre pour la vérifier")
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BadgeEligibilite(jugement.eligibilite.statut)
                    jugement.valeurScore?.let { BadgeScore(it) }
                    (jugement.chances as? EstimationChances.Estimee)?.let { BadgeChances(it.niveau) }
                }
            }
        }
    }
}

@Composable
private fun LigneIcone(icone: ImageVector, texte: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = texte,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
