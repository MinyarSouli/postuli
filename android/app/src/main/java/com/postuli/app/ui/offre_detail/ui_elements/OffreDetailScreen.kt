package com.postuli.app.ui.offre_detail.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.common.Constants
import com.postuli.app.domain.models.Jugement
import com.postuli.app.domain.models.OffreDetail
import com.postuli.app.domain.models.peutPostuler
import com.postuli.app.ui.BandeauHorsLigne
import com.postuli.app.ui.EtatErreur
import com.postuli.app.ui.LigneMiseAJour
import com.postuli.app.ui.offre_detail.state_holder.OffreDetailViewModel
import com.postuli.app.ui.offre_list.ui_elements.BadgeEcheance
import com.postuli.app.ui.offre_list.ui_elements.BadgeStatut
import com.postuli.app.ui.offre_list.ui_elements.enFrancais

/**
 * Détail d'une offre (BF10), comme CoinDetailScreen dans Crypto, avec le loader et l'erreur hors du ?.let.
 * Lu dans le cache Room : un détail déjà ouvert reste consultable hors ligne.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OffreDetailScreen(
    onRetour: () -> Unit,
    onVoirCandidatures: () -> Unit,
    onRemplirFormulaire: (Long) -> Unit,
    viewModel: OffreDetailViewModel = hiltViewModel()
) {
    val state = viewModel.state.value

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Détail de l'offre") },
            navigationIcon = {
                IconButton(onClick = onRetour) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                }
            }
        )
        state.offreDetail?.let { offreDetail ->
            if (state.error.isNotBlank()) {
                BandeauHorsLigne(
                    misAJourLe = offreDetail.misAJourLe,
                    onReessayer = viewModel::rafraichir,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                )
            } else {
                LigneMiseAJour(
                    misAJourLe = offreDetail.misAJourLe,
                    modifier = Modifier.padding(start = 20.dp, end = 16.dp, bottom = 8.dp)
                )
            }
        }
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.offreDetail != null,
            onRefresh = viewModel::rafraichir,
            modifier = Modifier.fillMaxSize()
        ) {
            state.offreDetail?.let { offreDetail ->
                ContenuDetail(offreDetail, state.jugement) {
                    CandidatureOffre(
                        candidature = state.candidature,
                        peutPostuler = offreDetail.peutPostuler(),
                        jugement = state.jugement,
                        postulationEnCours = state.postulationEnCours,
                        message = state.messagePostulation,
                        onPostuler = viewModel::postuler,
                        onVoirCandidatures = onVoirCandidatures,
                        onRemplirFormulaire = { onRemplirFormulaire(offreDetail.id) }
                    )
                }
            }
            // Correction par rapport à CoinDetailScreen : ces blocs sont EN DEHORS du ?.let,
            // sinon ils ne s'affichent jamais (offreDetail est null tant que le détail n'est pas en cache).
            if (state.offreDetail == null) {
                when {
                    !state.cacheLu || state.isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    state.error.isNotBlank() -> {
                        EtatErreur(
                            message = if (state.error == Constants.MESSAGE_SERVEUR_INJOIGNABLE) {
                                "Le détail de cette offre n'a pas encore été téléchargé sur le téléphone. ${state.error}"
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContenuDetail(offreDetail: OffreDetail, jugement: Jugement?, maCandidature: @Composable () -> Unit) {
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BadgeStatut(offreDetail.statut)
                BadgeEcheance(offreDetail.dateLimite)
            }
            Spacer(modifier = Modifier.height(12.dp))
            offreDetail.type?.let {
                Text(
                    text = it.libelle.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = offreDetail.titre,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${offreDetail.etablissement.nom} · ${offreDetail.etablissement.ville}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            offreDetail.domaine?.let {
                Text(
                    text = "Domaine : ${it.replaceFirstChar(Char::uppercase)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Section(titre = "Mon éligibilité") {
                if (jugement != null) {
                    JugementOffre(jugement)
                } else {
                    Text(
                        text = "Ton dossier n'est pas encore sur le téléphone : ouvre l'onglet Dossier (avec Internet) " +
                            "pour que l'app vérifie ton éligibilité.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Section(titre = "Ma candidature") {
                maCandidature()
            }
        }
        item {
            Section(titre = "Calendrier et places") {
                LigneInfo(Icons.Outlined.EventAvailable, "Ouverture", offreDetail.dateOuverture?.enFrancais() ?: "Non précisée")
                LigneInfo(Icons.Outlined.Event, "Date limite", offreDetail.dateLimite?.enFrancais() ?: "Non précisée")
                LigneInfo(Icons.Outlined.Groups, "Places", offreDetail.nbPlaces?.toString() ?: "Non précisé")
            }
        }
        if (jugement == null) {
            item {
                Section(titre = "Conditions d'admission") {
                    ConditionsOffre(offreDetail.conditions)
                }
            }
        }
        item {
            Section(titre = "Pièces demandées") {
                if (offreDetail.piecesRequises.isEmpty()) {
                    Text(
                        text = "Aucune pièce précisée.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        offreDetail.piecesRequises.forEach { PieceTag(typeDocument = it) }
                    }
                }
            }
        }
        item {
            Section(titre = "Calcul du score") {
                FormuleScore(offreDetail.formuleScore)
                Spacer(modifier = Modifier.height(8.dp))
                LigneInfo(
                    icone = Icons.AutoMirrored.Outlined.TrendingUp,
                    libelle = "Seuil de l'année précédente",
                    valeur = offreDetail.seuilAnneePrecedente?.let { nombreFr(it) } ?: "Inconnu"
                )
            }
        }
        offreDetail.lienOfficiel?.let { lien ->
            item {
                Button(
                    onClick = {
                        // Aucun navigateur installé : on ne fait rien plutôt que de planter
                        runCatching { uriHandler.openUri(lien) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Voir l'appel officiel")
                }
            }
        }
    }
}

/** Carte arrondie avec un titre de section. */
@Composable
private fun Section(titre: String, contenu: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = titre,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            contenu()
        }
    }
}

@Composable
private fun LigneInfo(icone: ImageVector, libelle: String, valeur: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = libelle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valeur,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
