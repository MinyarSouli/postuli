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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.ui.BandeauErreur
import com.postuli.app.ui.BoutonPrincipal
import com.postuli.app.ui.ChampTexte
import com.postuli.app.ui.auth.state_holder.InscriptionViewModel
import com.postuli.app.ui.auth.state_holder.ValidationAuth

/** Écran d'inscription (BF1) : nom, prénom, email, mot de passe et sa confirmation. */
@Composable
fun InscriptionScreen(
    onInscrit: () -> Unit,
    onRetourConnexion: () -> Unit,
    viewModel: InscriptionViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    val focusManager = LocalFocusManager.current

    // Compte créé : l'étudiante est connectée, MainActivity ouvre l'onglet Offres
    val inscrit = rememberUpdatedState(onInscrit)
    LaunchedEffect(state.estInscrit) {
        if (state.estInscrit) inscrit.value()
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
            titre = "Créer un compte",
            sousTitre = "Un seul dossier, toutes tes candidatures."
        )
        Spacer(modifier = Modifier.height(32.dp))

        ChampTexte(
            valeur = state.nom,
            onValeurChange = viewModel::onNomChange,
            label = "Nom",
            icone = Icons.Outlined.Badge,
            erreur = state.erreurNom,
            capitalisation = KeyboardCapitalization.Words,
            enabled = !state.isLoading
        )
        Spacer(modifier = Modifier.height(8.dp))
        ChampTexte(
            valeur = state.prenom,
            onValeurChange = viewModel::onPrenomChange,
            label = "Prénom",
            icone = Icons.Outlined.Person,
            erreur = state.erreurPrenom,
            capitalisation = KeyboardCapitalization.Words,
            enabled = !state.isLoading
        )
        Spacer(modifier = Modifier.height(8.dp))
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
            label = "Mot de passe (${ValidationAuth.MOT_DE_PASSE_MIN} caractères minimum)",
            erreur = state.erreurMotDePasse,
            imeAction = ImeAction.Next,
            onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
            enabled = !state.isLoading
        )
        Spacer(modifier = Modifier.height(8.dp))
        ChampMotDePasse(
            valeur = state.confirmation,
            onValeurChange = viewModel::onConfirmationChange,
            label = "Confirme le mot de passe",
            erreur = state.erreurConfirmation,
            imeAction = ImeAction.Done,
            onImeAction = {
                focusManager.clearFocus()
                viewModel.sInscrire()
            },
            enabled = !state.isLoading
        )

        if (state.error.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            BandeauErreur(message = state.error)
        }

        Spacer(modifier = Modifier.height(24.dp))
        BoutonPrincipal(
            texte = "Créer mon compte",
            isLoading = state.isLoading,
            onClick = {
                focusManager.clearFocus()
                viewModel.sInscrire()
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Déjà un compte ?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onRetourConnexion, enabled = !state.isLoading) {
                Text("Se connecter")
            }
        }
    }
}
