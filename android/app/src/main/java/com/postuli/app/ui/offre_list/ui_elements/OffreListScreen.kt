package com.postuli.app.ui.offre_list.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.Offre
import com.postuli.app.ui.BandeauHorsLigne
import com.postuli.app.ui.EtatErreur
import com.postuli.app.ui.EtatVide
import com.postuli.app.ui.LigneMiseAJour
import com.postuli.app.ui.estHorsLigne
import com.postuli.app.ui.offre_list.state_holder.OffreListViewModel

/**
 * Onglet Offres : filtres, fraîcheur du cache, puis liste (comme CoinListScreen dans Crypto).
 * La liste vient toujours du cache Room ; tirer vers le bas demande une mise à jour au serveur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OffreListScreen(
    onItemClick: (Offre) -> Unit,
    viewModel: OffreListViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    val cacheVide = state.misAJourLe == null
    var groupeOuvert by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Offres") },
            actions = {
                // Candidature groupée (BF17) : visible seulement s'il y a au moins une offre où postuler
                if (state.candidatureGroupee.isNotEmpty()) {
                    IconButton(onClick = {
                        viewModel.effacerMessageGroupe()
                        groupeOuvert = true
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.PlaylistAddCheck, contentDescription = "Postuler en groupe")
                    }
                }
            }
        )
        if (state.messageGroupe.isNotBlank()) {
            Card(
                onClick = viewModel::effacerMessageGroupe,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            ) {
                Text(
                    text = state.messageGroupe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        FiltresOffresBar(
            filtres = state.filtres,
            domaines = state.domainesDisponibles,
            villes = state.villesDisponibles,
            onFiltresChange = viewModel::onFiltresChange
        )
        state.misAJourLe?.let { misAJourLe ->
            if (estHorsLigne(state.reseauDisponible, state.error)) {
                BandeauHorsLigne(
                    misAJourLe = misAJourLe,
                    onReessayer = viewModel::rafraichir,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                )
            } else {
                LigneMiseAJour(
                    misAJourLe = misAJourLe,
                    modifier = Modifier.padding(start = 20.dp, end = 16.dp, bottom = 8.dp)
                )
            }
        }

        PullToRefreshBox(
            // La roue du haut seulement quand une liste est déjà affichée ; sinon, loader au centre
            isRefreshing = state.isLoading && !cacheVide,
            onRefresh = viewModel::rafraichir,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.offres, key = { it.offre.id }) { offreJugee ->
                    OffreListItem(
                        offreJugee = offreJugee,
                        onItemClick = onItemClick
                    )
                }
            }
            // États affichés hors du contenu, seulement quand aucune offre n'est affichée
            if (state.offres.isEmpty()) {
                when {
                    !state.cacheLu || (state.isLoading && cacheVide) -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    state.error.isNotBlank() && cacheVide -> {
                        // Rien en cache et pas de serveur : il n'y a rien à montrer
                        EtatErreur(
                            message = state.error,
                            onReessayer = viewModel::rafraichir,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    else -> {
                        val filtresParDefaut = state.filtres == FiltresOffres()
                        EtatVide(
                            icone = Icons.Outlined.SearchOff,
                            titre = if (filtresParDefaut) "Aucune offre ouverte pour le moment" else "Aucune offre ne correspond",
                            message = if (filtresParDefaut) {
                                "Les nouveaux appels à candidature apparaîtront ici. Retire « Ouvertes uniquement » pour voir les offres fermées."
                            } else {
                                "Essaie d'autres filtres, ou efface-les pour revoir toutes les offres ouvertes."
                            },
                            libelleAction = if (filtresParDefaut) null else "Effacer les filtres",
                            onAction = viewModel::effacerFiltres,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }

    if (groupeOuvert) {
        CandidatureGroupeeDialog(
            parDomaine = state.candidatureGroupee,
            onConfirmer = { domaine ->
                groupeOuvert = false
                viewModel.postulerEnGroupe(domaine)
            },
            onFermer = { groupeOuvert = false }
        )
    }
}
