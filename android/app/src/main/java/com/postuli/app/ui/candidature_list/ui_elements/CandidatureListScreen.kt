package com.postuli.app.ui.candidature_list.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.ui.BandeauErreur
import com.postuli.app.ui.BandeauHorsLigne
import com.postuli.app.ui.EtatErreur
import com.postuli.app.ui.EtatVide
import com.postuli.app.ui.LigneMiseAJour
import com.postuli.app.ui.candidature_list.state_holder.CandidatureListViewModel
import com.postuli.app.ui.estHorsLigne

/**
 * Onglet Candidatures (BF18, BF19) : avertissement des dates limites proches, puis une carte par candidature.
 * Lu dans le cache Room : consultable et modifiable hors ligne (les changements partent avec SyncWorker).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CandidatureListScreen(
    onOuvrirOffre: (Long) -> Unit,
    onRemplirFormulaire: (Long) -> Unit,
    viewModel: CandidatureListViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    // Candidature pour laquelle on demande « As-tu vraiment envoyé ? » (offreId)
    var aDeclarer by rememberSaveable { mutableStateOf<Long?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Mes candidatures") })
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.candidatures.isNotEmpty(),
            onRefresh = viewModel::rafraichir,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                state.misAJourLe?.let { misAJourLe ->
                    item {
                        if (estHorsLigne(state.reseauDisponible, state.error)) {
                            BandeauHorsLigne(misAJourLe = misAJourLe, onReessayer = viewModel::rafraichir)
                        } else {
                            LigneMiseAJour(misAJourLe = misAJourLe, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
                if (state.messageAction.isNotBlank()) {
                    item { BandeauErreur(message = state.messageAction) }
                }
                if (state.urgentes.isNotEmpty()) {
                    item { BandeauDateLimite(state.urgentes) }
                }
                items(state.candidatures, key = { it.offreId }) { candidature ->
                    CandidatureListItem(
                        candidature = candidature,
                        onOuvrirOffre = { onOuvrirOffre(candidature.offreId) },
                        onDeclarerEnvoi = { aDeclarer = candidature.offreId },
                        onRemplirFormulaire = { onRemplirFormulaire(candidature.offreId) },
                        onChangerStatut = { statut ->
                            viewModel.effacerMessage()
                            viewModel.changerStatut(candidature.offreId, statut)
                        },
                        onRetirer = { viewModel.retirer(candidature.offreId) }
                    )
                }
            }
            // États hors du contenu, seulement quand il n'y a aucune candidature à montrer
            if (state.candidatures.isEmpty()) {
                when {
                    !state.cacheLu || state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    state.error.isNotBlank() && state.misAJourLe == null -> EtatErreur(
                        message = state.error,
                        onReessayer = viewModel::rafraichir,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    else -> EtatVide(
                        icone = Icons.Outlined.WorkOutline,
                        titre = "Aucune candidature pour le moment",
                        message = "Ouvre une offre et touche « Postuler » : ta candidature apparaîtra ici, avec son statut.",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }

    aDeclarer?.let { offreId ->
        AlertDialog(
            onDismissRequest = { aDeclarer = null },
            icon = { Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null) },
            title = { Text("As-tu envoyé ta candidature ?") },
            text = {
                Text(
                    "Confirme seulement si tu as envoyé ton dossier sur le site de l'établissement. " +
                        "Le statut deviendra « Envoyée · déclarée » quand le serveur l'aura enregistré."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    aDeclarer = null
                    viewModel.effacerMessage()
                    viewModel.changerStatut(offreId, StatutCandidature.ENVOYEE_DECLAREE)
                }) { Text("Oui, je l'ai envoyée") }
            },
            dismissButton = {
                TextButton(onClick = { aDeclarer = null }) { Text("Pas encore") }
            }
        )
    }
}
