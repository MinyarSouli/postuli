package com.postuli.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * États communs à tous les écrans qui chargent des données : erreur avec « Réessayer » et liste vide.
 * Ils sont posés au centre de l'écran, en dehors du contenu (comme le loader de Crypto).
 */
@Composable
fun EtatErreur(
    message: String,
    onReessayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    EtatCentre(
        icone = Icons.Outlined.CloudOff,
        couleurFond = MaterialTheme.colorScheme.errorContainer,
        couleurIcone = MaterialTheme.colorScheme.onErrorContainer,
        titre = "Oups, ça n'a pas marché",
        message = message,
        modifier = modifier
    ) {
        Button(onClick = onReessayer) {
            Icon(Icons.Outlined.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Réessayer")
        }
    }
}

@Composable
fun EtatVide(
    icone: ImageVector,
    titre: String,
    message: String,
    modifier: Modifier = Modifier,
    libelleAction: String? = null,
    onAction: () -> Unit = {}
) {
    EtatCentre(
        icone = icone,
        couleurFond = MaterialTheme.colorScheme.primaryContainer,
        couleurIcone = MaterialTheme.colorScheme.onPrimaryContainer,
        titre = titre,
        message = message,
        modifier = modifier
    ) {
        if (libelleAction != null) {
            OutlinedButton(onClick = onAction) {
                Text(libelleAction)
            }
        }
    }
}

@Composable
private fun EtatCentre(
    icone: ImageVector,
    couleurFond: Color,
    couleurIcone: Color,
    titre: String,
    message: String,
    modifier: Modifier,
    action: @Composable () -> Unit
) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(couleurFond, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icone, contentDescription = null, tint = couleurIcone, modifier = Modifier.size(40.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = titre,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        action()
    }
}
