package com.postuli.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.BuildConfig
import com.postuli.app.common.Constants
import com.postuli.app.ui.parametres_serveur.state_holder.RechercheServeurViewModel

/** Vrai si ce message veut dire « le serveur ne répond pas » : c'est là qu'on propose de le chercher. */
fun estServeurInjoignable(message: String): Boolean = message == Constants.MESSAGE_SERVEUR_INJOIGNABLE

/**
 * Bouton « Rechercher le serveur » (correctif 04, debug seulement) : cherche le PC sur le réseau local
 * (mDNS, puis balayage) et, s'il est trouvé, appelle [onTrouve] (par exemple « Réessayer »).
 */
@Composable
fun BoutonRechercherServeur(
    onTrouve: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RechercheServeurViewModel = hiltViewModel()
) {
    if (!BuildConfig.DEBUG) return
    val state = viewModel.state.value
    val trouve = rememberUpdatedState(onTrouve)
    LaunchedEffect(state.trouve) {
        if (state.trouve) {
            viewModel.trouveTraite()
            trouve.value()
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(onClick = viewModel::rechercher, enabled = !state.isLoading) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Outlined.Search, contentDescription = null)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (state.isLoading) "Recherche du serveur…" else "Rechercher le serveur")
        }
        val texte = state.error.ifBlank { state.message }
        if (texte.isNotBlank()) {
            Text(
                text = texte,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.error.isNotBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
