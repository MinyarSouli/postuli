package com.postuli.app.ui.dossier.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
        EditeurListe(
            titre = "Domaines",
            description = "Touche une proposition (domaines des offres) ou ajoute le tien.",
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
