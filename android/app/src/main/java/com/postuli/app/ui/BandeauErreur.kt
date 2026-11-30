package com.postuli.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Carte rouge qui affiche le message d'erreur renvoyé par le serveur (ou « serveur injoignable »).
 * Correctif 04 : pour « serveur injoignable », propose « Rechercher le serveur » ; [onServeurTrouve] permet de
 * réessayer tout seul une fois le serveur trouvé.
 */
@Composable
fun BandeauErreur(message: String, onServeurTrouve: () -> Unit = {}) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = message, style = MaterialTheme.typography.bodyMedium)
            }
            if (estServeurInjoignable(message)) {
                BoutonRechercherServeur(
                    onTrouve = onServeurTrouve,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
        }
    }
}
