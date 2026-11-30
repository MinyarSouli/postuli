package com.postuli.app.ui.parametres_serveur.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.ui.BandeauErreur
import com.postuli.app.ui.BoutonPrincipal
import com.postuli.app.ui.BoutonRechercherServeur
import com.postuli.app.ui.ChampTexte
import com.postuli.app.ui.parametres_serveur.state_holder.ParametresServeurViewModel
import com.postuli.app.ui.theme.PostuliCouleurs

/**
 * Paramètres serveur (correctif 04, debug seulement), ouvert depuis l'écran de connexion : adresse du PC utilisée
 * et son état, recherche automatique, et saisie à la main en secours.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParametresServeurScreen(
    onRetour: () -> Unit,
    viewModel: ParametresServeurViewModel = hiltViewModel()
) {
    val state = viewModel.state.value

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Paramètres serveur") },
            navigationIcon = {
                IconButton(onClick = onRetour) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                }
            }
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Adresse utilisée", style = MaterialTheme.typography.titleSmall)
                    Text(text = state.adresse, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Monospace)
                    EtatAdresse(state.repond)
                    BoutonRechercherServeur(onTrouve = viewModel::tester, modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "L'app trouve le PC toute seule : annonce du serveur sur le réseau (mDNS), puis recherche " +
                            "sur le Wi-Fi ou le partage de connexion du téléphone. Le téléphone et le PC doivent être " +
                            "sur le même réseau.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text("Saisir l'adresse à la main", style = MaterialTheme.typography.titleMedium)
            ChampTexte(
                valeur = state.saisie,
                onValeurChange = viewModel::onSaisieChange,
                label = "Adresse du serveur (ex. 192.168.1.111:8080)",
                icone = Icons.Outlined.Dns,
                erreur = null,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
                enabled = !state.isLoading
            )
            Text(
                text = "Câble USB : sur le PC, lance « adb reverse tcp:8080 tcp:8080 », puis saisis 127.0.0.1:8080.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (state.error.isNotBlank()) BandeauErreur(message = state.error)
            if (state.message.isNotBlank()) {
                Pastille(Icons.Outlined.CheckCircle, state.message, PostuliCouleurs.succes.conteneur, PostuliCouleurs.succes.surConteneur)
            }
            BoutonPrincipal(texte = "Vérifier et enregistrer", isLoading = state.isLoading, onClick = viewModel::enregistrer)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun EtatAdresse(repond: Boolean?) {
    when (repond) {
        null -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Vérification…", style = MaterialTheme.typography.bodyMedium)
        }
        true -> Pastille(Icons.Outlined.CheckCircle, "Le serveur répond", PostuliCouleurs.succes.conteneur,
            PostuliCouleurs.succes.surConteneur)
        false -> Pastille(Icons.Outlined.CloudOff, "Le serveur ne répond pas", MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer)
    }
}

/** Petite étiquette colorée, comme les badges des offres. */
@Composable
private fun Pastille(icone: ImageVector, texte: String, fond: Color, contenu: Color) {
    Surface(color = fond, contentColor = contenu, shape = RoundedCornerShape(12.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icone, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(texte, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
