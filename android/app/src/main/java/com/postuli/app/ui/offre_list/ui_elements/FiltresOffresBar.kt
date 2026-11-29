package com.postuli.app.ui.offre_list.ui_elements

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.TypeOffre

/**
 * Rangée de puces au-dessus de la liste : Ouvertes, Classer par score (BF15), Type, Domaine, Ville (BF9).
 * Elle ne filtre rien elle-même : elle renvoie les nouveaux filtres au ViewModel, qui relance la recherche.
 */
@Composable
fun FiltresOffresBar(
    filtres: FiltresOffres,
    domaines: List<String>,
    villes: List<String>,
    onFiltresChange: (FiltresOffres) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = filtres.ouvertesUniquement,
            onClick = { onFiltresChange(filtres.copy(ouvertesUniquement = !filtres.ouvertesUniquement)) },
            label = { Text("Ouvertes uniquement") },
            leadingIcon = if (filtres.ouvertesUniquement) {
                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
            } else {
                null
            }
        )
        FilterChip(
            selected = filtres.classerParScore,
            onClick = { onFiltresChange(filtres.copy(classerParScore = !filtres.classerParScore)) },
            label = { Text("Classer par score") },
            leadingIcon = {
                Icon(
                    if (filtres.classerParScore) Icons.Filled.Check else Icons.AutoMirrored.Filled.Sort,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            }
        )
        PuceMenu(
            libelleSansChoix = "Type",
            choix = filtres.type,
            options = TypeOffre.entries,
            libelle = { it.libelle },
            onChoix = { onFiltresChange(filtres.copy(type = it)) }
        )
        PuceMenu(
            libelleSansChoix = "Domaine",
            choix = filtres.domaine,
            options = domaines,
            libelle = { it.replaceFirstChar(Char::uppercase) },
            onChoix = { onFiltresChange(filtres.copy(domaine = it)) }
        )
        PuceMenu(
            libelleSansChoix = "Ville",
            choix = filtres.ville,
            options = villes,
            libelle = { it },
            onChoix = { onFiltresChange(filtres.copy(ville = it)) }
        )
    }
}

/** Puce qui ouvre un menu : « Tous » efface le filtre, une option le choisit. */
@Composable
private fun <T> PuceMenu(
    libelleSansChoix: String,
    choix: T?,
    options: List<T>,
    libelle: (T) -> String,
    onChoix: (T?) -> Unit
) {
    // Ouverture du menu : simple état d'affichage, propre à la puce
    var menuOuvert by remember { mutableStateOf(false) }

    Box {
        FilterChip(
            selected = choix != null,
            onClick = { menuOuvert = true },
            label = { Text(choix?.let(libelle) ?: libelleSansChoix) },
            trailingIcon = {
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
            }
        )
        DropdownMenu(expanded = menuOuvert, onDismissRequest = { menuOuvert = false }) {
            DropdownMenuItem(
                text = { Text("Tous") },
                onClick = {
                    menuOuvert = false
                    onChoix(null)
                }
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(libelle(option)) },
                    leadingIcon = if (option == choix) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else {
                        null
                    },
                    onClick = {
                        menuOuvert = false
                        onChoix(option)
                    }
                )
            }
        }
    }
}
