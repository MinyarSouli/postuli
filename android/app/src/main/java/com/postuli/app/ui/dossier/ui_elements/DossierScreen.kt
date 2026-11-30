package com.postuli.app.ui.dossier.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.common.Constants
import com.postuli.app.domain.models.ChampDossier
import com.postuli.app.domain.models.DossierComplet
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.TypeDocument
import com.postuli.app.ui.BandeauHorsLigne
import com.postuli.app.ui.EtatErreur
import com.postuli.app.ui.LigneMiseAJour
import com.postuli.app.ui.dossier.state_holder.DossierViewModel
import com.postuli.app.ui.estHorsLigne

/**
 * Onglet Dossier : complétude, état de l'envoi et les 4 sections du dossier unique (BF3 à BF7).
 * Lu dans le cache Room : consultable et modifiable hors ligne une fois téléchargé.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DossierScreen(
    onInfosPersonnelles: () -> Unit,
    onParcours: () -> Unit,
    onDocuments: () -> Unit,
    onPreferences: () -> Unit,
    viewModel: DossierViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    val dossierComplet = state.dossierComplet

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Mon dossier") })
        PullToRefreshBox(
            isRefreshing = state.isLoading && dossierComplet?.dossier != null,
            onRefresh = viewModel::rafraichir,
            modifier = Modifier.fillMaxSize()
        ) {
            dossierComplet?.takeIf { it.dossier != null }?.let { complet ->
                ContenuDossier(
                    complet = complet,
                    horsLigne = estHorsLigne(state.reseauDisponible, state.error),
                    onReessayer = viewModel::rafraichir,
                    onInfosPersonnelles = onInfosPersonnelles,
                    onParcours = onParcours,
                    onDocuments = onDocuments,
                    onPreferences = onPreferences
                )
            }
            // États hors du contenu : seulement tant que le dossier n'a jamais été téléchargé
            if (dossierComplet?.dossier == null) {
                when {
                    !state.cacheLu || state.isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    state.error.isNotBlank() -> {
                        EtatErreur(
                            message = if (state.error == Constants.MESSAGE_SERVEUR_INJOIGNABLE) {
                                "Ton dossier n'a pas encore été téléchargé sur le téléphone. ${state.error}"
                            } else {
                                state.error
                            },
                            onReessayer = viewModel::rafraichir,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContenuDossier(
    complet: DossierComplet,
    horsLigne: Boolean,
    onReessayer: () -> Unit,
    onInfosPersonnelles: () -> Unit,
    onParcours: () -> Unit,
    onDocuments: () -> Unit,
    onPreferences: () -> Unit
) {
    val dossier = complet.dossier ?: return
    val documents = complet.documents
    val pieceRefusee = documents.any { it.syncStatus == SyncStatus.FAILED }
    val statutGlobal = when {
        dossier.syncStatus == SyncStatus.FAILED || pieceRefusee -> SyncStatus.FAILED
        dossier.syncStatus == SyncStatus.PENDING || documents.any { it.syncStatus == SyncStatus.PENDING } -> SyncStatus.PENDING
        else -> SyncStatus.SYNCED
    }
    val messageRefus = dossier.messageErreur
        ?: if (pieceRefusee) "Une pièce a été refusée : ouvre « Pièces du dossier » pour la remplacer." else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        dossier.misAJourLe?.let { misAJourLe ->
            item {
                if (horsLigne) {
                    BandeauHorsLigne(misAJourLe = misAJourLe, onReessayer = onReessayer)
                } else {
                    LigneMiseAJour(misAJourLe = misAJourLe)
                }
            }
        }
        complet.completude?.let { completude -> item { CarteCompletude(completude) } }
        item { CarteEnvoi(statut = statutGlobal, message = messageRefus) }
        item {
            CarteSection(
                icone = Icons.Outlined.Badge,
                titre = "Informations personnelles",
                resume = resumeChamps(ChampDossier.CHAMPS_INFOS_PERSONNELLES.count { it.estRempli(dossier) }, ChampDossier.CHAMPS_INFOS_PERSONNELLES.size),
                onClick = onInfosPersonnelles
            )
        }
        item {
            CarteSection(
                icone = Icons.Outlined.School,
                titre = "Parcours",
                resume = resumeChamps(ChampDossier.CHAMPS_PARCOURS.count { it.estRempli(dossier) }, ChampDossier.CHAMPS_PARCOURS.size),
                onClick = onParcours
            )
        }
        item {
            val obligatoires = TypeDocument.entries.filter { it.obligatoire }
            val presentes = obligatoires.count { type -> documents.any { it.type == type && it.syncStatus != SyncStatus.FAILED } }
            CarteSection(
                icone = Icons.Outlined.Description,
                titre = "Pièces du dossier",
                resume = "$presentes / ${obligatoires.size} pièces obligatoires",
                onClick = onDocuments
            )
        }
        item {
            val nbChoix = dossier.domaines.size + dossier.typesSouhaites.size + dossier.villes.size
            CarteSection(
                icone = Icons.Outlined.Tune,
                titre = "Préférences",
                resume = if (nbChoix == 0) {
                    "Facultatif : domaines, types et villes qui t'intéressent"
                } else {
                    "${dossier.domaines.size} domaine(s) · ${dossier.typesSouhaites.size} type(s) · ${dossier.villes.size} ville(s)"
                },
                onClick = onPreferences
            )
        }
    }
}

private fun resumeChamps(remplis: Int, total: Int): String =
    if (remplis == total) "Complet · $total / $total champs" else "$remplis / $total champs remplis"
