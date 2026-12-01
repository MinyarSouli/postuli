package com.postuli.app.ui.dossier.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.domain.models.TypeOffre
import com.postuli.app.ui.dossier.state_holder.FormulaireDossierViewModel

/**
 * Préférences du dossier (BF6) : domaines, types de formation et villes.
 * Facultatives (elles ne comptent pas dans la complétude) ; elles serviront aux notifications (phase 16).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreferencesScreen(
    onRetour: () -> Unit,
    viewModel: FormulaireDossierViewModel = hiltViewModel()
) {
    val state = viewModel.state.value

    FormulaireSection(
        titre = "Préférences",
        state = state,
        onRetour = onRetour,
        onEnregistrer = viewModel::enregistrer
    ) {
        TitreGroupe("Types de formation")
        Text(
            "Les formations qui t'intéressent.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TypeOffre.entries.forEach { type ->
                val choisi = type in state.typesSouhaites
                FilterChip(
                    selected = choisi,
                    onClick = { viewModel.basculerType(type) },
                    label = { Text(type.libelle) },
                    leadingIcon = if (choisi) {
                        { Icon(Icons.Outlined.Check, contentDescription = null) }
                    } else {
                        null
                    }
                )
            }
        }
        // Correctif 06 : sans domaine choisi, aucune notification de nouvelle offre
        if (state.domaines.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.NotificationsOff, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Choisis au moins un domaine pour recevoir les notifications de nouvelles offres.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        EditeurListe(
            titre = "Domaines",
            description = "Touche une proposition (domaines courants et domaines des offres) ou ajoute le tien.",
            valeurs = state.domaines,
            suggestions = state.domainesSuggeres,
            labelChamp = "Autre domaine",
            onAjouter = viewModel::ajouterDomaine,
            onRetirer = viewModel::retirerDomaine
        )
        EditeurListe(
            titre = "Villes",
            description = "Les villes où tu veux étudier.",
            valeurs = state.villes,
            suggestions = state.villesSuggerees,
            labelChamp = "Autre ville",
            onAjouter = viewModel::ajouterVille,
            onRetirer = viewModel::retirerVille
        )
    }
}
