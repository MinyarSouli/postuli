package com.postuli.app.ui.auth.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.BuildConfig
import com.postuli.app.ui.BandeauErreur
import com.postuli.app.ui.BoutonPrincipal
import com.postuli.app.ui.ChampTexte
import com.postuli.app.ui.auth.state_holder.ConnexionViewModel

/** Écran de connexion (BF2) : email, mot de passe, lien vers l'inscription. */
@Composable
fun ConnexionScreen(
    onConnecte: () -> Unit,
    onCreerCompte: () -> Unit,
    onParametresServeur: () -> Unit,
    viewModel: ConnexionViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    val focusManager = LocalFocusManager.current

    // Connexion réussie : on prévient MainActivity une seule fois, qui ouvre l'onglet Offres
    val connecte = rememberUpdatedState(onConnecte)
    LaunchedEffect(state.estConnecte) {
        if (state.estConnecte) connecte.value()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EnTeteAuth(
            titre = "Connexion",
            sousTitre = "Content de te revoir ! Connecte-toi pour retrouver ton dossier et tes candidatures."
        )
        Spacer(modifier = Modifier.height(32.dp))

        ChampTexte(
            valeur = state.email,
            onValeurChange = viewModel::onEmailChange,
            label = "Email",
            icone = Icons.Outlined.Email,
            erreur = state.erreurEmail,
            keyboardType = KeyboardType.Email,
            enabled = !state.isLoading
        )
        Spacer(modifier = Modifier.height(8.dp))
        ChampMotDePasse(
            valeur = state.motDePasse,
            onValeurChange = viewModel::onMotDePasseChange,
            label = "Mot de passe",
            erreur = state.erreurMotDePasse,
            imeAction = ImeAction.Done,
            onImeAction = {
                focusManager.clearFocus()
                viewModel.seConnecter()
            },
            enabled = !state.isLoading
        )

        if (state.error.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            // Serveur retrouvé (correctif 04) : la connexion est relancée avec les mêmes identifiants
            BandeauErreur(message = state.error, onServeurTrouve = viewModel::seConnecter)
        }

        Spacer(modifier = Modifier.height(24.dp))
        BoutonPrincipal(
            texte = "Se connecter",
            isLoading = state.isLoading,
            onClick = {
                focusManager.clearFocus()
                viewModel.seConnecter()
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Pas encore de compte ?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onCreerCompte, enabled = !state.isLoading) {
                Text("Créer un compte")
            }
        }
        // Secours (correctif 04, debug) : voir ou saisir l'adresse du serveur
        if (BuildConfig.DEBUG) {
            TextButton(onClick = onParametresServeur, enabled = !state.isLoading) {
                Icon(Icons.Outlined.Dns, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Paramètres serveur")
            }
        }
    }
}
