package com.postuli.app.ui.offre_list.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.Offre
import com.postuli.app.ui.EtatErreur
import com.postuli.app.ui.EtatVide
import com.postuli.app.ui.offre_list.state_holder.OffreListViewModel

/** Onglet Offres : filtres puis liste des offres (comme CoinListScreen dans Crypto). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OffreListScreen(
    onItemClick: (Offre) -> Unit,
    viewModel: OffreListViewModel = hiltViewModel()
) {
    val state = viewModel.state.value

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Offres") })
        FiltresOffresBar(
            filtres = state.filtres,
            domaines = state.domainesDisponibles,
            villes = state.villesDisponibles,
            onFiltresChange = viewModel::onFiltresChange
        )

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.offres, key = { it.id }) { offre ->
                    OffreListItem(
                        offre = offre,
                        onItemClick = { onItemClick(offre) }
                    )
                }
            }
            if (!state.isLoading && state.error.isBlank() && state.offres.isEmpty()) {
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
            if (state.error.isNotBlank()) {
                EtatErreur(
                    message = state.error,
                    onReessayer = viewModel::reessayer,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}
