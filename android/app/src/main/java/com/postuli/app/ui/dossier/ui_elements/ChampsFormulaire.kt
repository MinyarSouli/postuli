package com.postuli.app.ui.dossier.ui_elements

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.memeLibelle
import com.postuli.app.ui.BandeauEnregistrementLocal
import com.postuli.app.ui.BandeauErreur
import com.postuli.app.ui.BoutonPrincipal
import com.postuli.app.ui.EtatVide
import com.postuli.app.ui.dossier.state_holder.FormulaireDossierState
import com.postuli.app.ui.enFrancais
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Cadre commun des écrans de saisie du dossier : barre de titre avec retour, contenu qui défile,
 * message d'erreur et bouton « Enregistrer ». Revient au dossier une fois l'enregistrement fait.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormulaireSection(
    titre: String,
    state: FormulaireDossierState,
    onRetour: () -> Unit,
    onEnregistrer: () -> Unit,
    contenu: @Composable ColumnScope.() -> Unit
) {
    val retour by rememberUpdatedState(onRetour)
    LaunchedEffect(state.estEnregistre) {
        if (state.estEnregistre) retour()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(titre) },
            navigationIcon = {
                IconButton(onClick = onRetour) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                }
            }
        )
        if (!state.estCharge) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (state.error.isNotBlank()) {
                    EtatVide(
                        icone = Icons.Outlined.CloudOff,
                        titre = "Dossier indisponible",
                        message = state.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }
            return@Column
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!state.reseauDisponible) {
                BandeauEnregistrementLocal()
            }
            contenu()
            if (state.error.isNotBlank()) {
                BandeauErreur(message = state.error)
            }
            BoutonPrincipal(texte = "Enregistrer", isLoading = state.isLoading, onClick = onEnregistrer)
            Text(
                text = "Enregistré d'abord sur le téléphone, puis envoyé au serveur dès que le réseau est disponible.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Petit titre qui regroupe des champs (ex. « Baccalauréat »). */
@Composable
fun TitreGroupe(texte: String) {
    Text(
        text = texte,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}

/** Champ date : un calendrier s'ouvre au toucher (pas de saisie au clavier, donc pas de date mal tapée). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChampDate(
    label: String,
    date: LocalDate?,
    onDateChange: (LocalDate?) -> Unit,
    erreur: String?,
    icone: ImageVector
) {
    var ouvert by remember { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = date?.enFrancais() ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = { Icon(icone, contentDescription = null) },
            trailingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = "Choisir la date") },
            isError = erreur != null,
            supportingText = erreur?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        // Calque transparent : le champ en lecture seule ne réagit pas au toucher, ce calque si
        Box(modifier = Modifier.matchParentSize().clickable { ouvert = true })
    }
    if (ouvert) {
        val etat = rememberDatePickerState(
            initialSelectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            yearRange = 1950..LocalDate.now().year
        )
        DatePickerDialog(
            onDismissRequest = { ouvert = false },
            confirmButton = {
                TextButton(onClick = {
                    // Le calendrier renvoie minuit UTC du jour choisi
                    onDateChange(etat.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() })
                    ouvert = false
                }) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { ouvert = false }) { Text("Annuler") }
            }
        ) {
            DatePicker(state = etat)
        }
    }
}

/** Champ à choix fermé (mention, session) : un menu s'ouvre au toucher. [options] : code → libellé. */
@Composable
fun ChampMenu(
    label: String,
    code: String,
    options: List<Pair<String, String>>,
    onChoix: (String) -> Unit,
    erreur: String?,
    icone: ImageVector
) {
    var ouvert by remember { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = options.firstOrNull { it.first == code }?.second ?: code,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = { Icon(icone, contentDescription = null) },
            trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
            isError = erreur != null,
            supportingText = erreur?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Box(modifier = Modifier.matchParentSize().clickable { ouvert = true })
        DropdownMenu(expanded = ouvert, onDismissRequest = { ouvert = false }) {
            DropdownMenuItem(text = { Text("Non précisé") }, onClick = { onChoix(""); ouvert = false })
            options.forEach { (codeOption, libelle) ->
                DropdownMenuItem(text = { Text(libelle) }, onClick = { onChoix(codeOption); ouvert = false })
            }
        }
    }
}

/**
 * Liste de valeurs libres (domaines, villes) : puces des valeurs choisies (toucher pour retirer),
 * propositions tirées des offres, et un champ pour en ajouter une autre.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditeurListe(
    titre: String,
    description: String,
    valeurs: List<String>,
    suggestions: List<String>,
    labelChamp: String,
    onAjouter: (String) -> Unit,
    onRetirer: (String) -> Unit
) {
    var saisie by rememberSaveable { mutableStateOf("") }
    val restantes = suggestions.filter { s -> valeurs.none { memeLibelle(it, s) } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TitreGroupe(titre)
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (valeurs.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                valeurs.forEach { valeur ->
                    InputChip(
                        selected = true,
                        onClick = { onRetirer(valeur) },
                        label = { Text(valeur) },
                        trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Retirer", modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }
        if (restantes.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                restantes.forEach { suggestion ->
                    SuggestionChip(
                        onClick = { onAjouter(suggestion) },
                        label = { Text(suggestion) },
                        icon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            val valider = {
                onAjouter(saisie)
                saisie = ""
            }
            OutlinedTextField(
                value = saisie,
                onValueChange = { saisie = it },
                label = { Text(labelChamp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { valider() }),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = valider, enabled = saisie.isNotBlank()) {
                Icon(Icons.Outlined.Add, contentDescription = "Ajouter")
            }
        }
    }
}
