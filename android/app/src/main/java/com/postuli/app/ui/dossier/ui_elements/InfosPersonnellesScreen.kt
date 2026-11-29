package com.postuli.app.ui.dossier.ui_elements

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.domain.models.ChampDossier
import com.postuli.app.ui.auth.ui_elements.ChampTexte
import com.postuli.app.ui.dossier.state_holder.FormulaireDossierViewModel

/** Informations personnelles du dossier (BF3) : CIN, naissance, téléphone, adresse. */
@Composable
fun InfosPersonnellesScreen(
    onRetour: () -> Unit,
    viewModel: FormulaireDossierViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    fun valeur(champ: ChampDossier) = state.valeurs[champ] ?: ""

    FormulaireSection(
        titre = "Informations personnelles",
        state = state,
        onRetour = onRetour,
        onEnregistrer = viewModel::enregistrer
    ) {
        ChampTexte(
            valeur = valeur(ChampDossier.CIN),
            onValeurChange = { viewModel.onValeurChange(ChampDossier.CIN, it.filter(Char::isDigit).take(8)) },
            label = "CIN (8 chiffres)",
            icone = Icons.Outlined.Badge,
            erreur = state.erreurs[ChampDossier.CIN],
            keyboardType = KeyboardType.Number
        )
        ChampDate(
            label = "Date de naissance",
            date = state.dateNaissance,
            onDateChange = viewModel::onDateNaissanceChange,
            erreur = state.erreurs[ChampDossier.DATE_NAISSANCE],
            icone = Icons.Outlined.Cake
        )
        ChampTexte(
            valeur = valeur(ChampDossier.LIEU_NAISSANCE),
            onValeurChange = { viewModel.onValeurChange(ChampDossier.LIEU_NAISSANCE, it) },
            label = "Lieu de naissance",
            icone = Icons.Outlined.LocationCity,
            erreur = state.erreurs[ChampDossier.LIEU_NAISSANCE],
            capitalisation = KeyboardCapitalization.Words
        )
        ChampTexte(
            valeur = valeur(ChampDossier.TELEPHONE),
            onValeurChange = { viewModel.onValeurChange(ChampDossier.TELEPHONE, it) },
            label = "Téléphone",
            icone = Icons.Outlined.Phone,
            erreur = state.erreurs[ChampDossier.TELEPHONE],
            keyboardType = KeyboardType.Phone
        )
        ChampTexte(
            valeur = valeur(ChampDossier.ADRESSE),
            onValeurChange = { viewModel.onValeurChange(ChampDossier.ADRESSE, it) },
            label = "Adresse",
            icone = Icons.Outlined.Home,
            erreur = state.erreurs[ChampDossier.ADRESSE],
            capitalisation = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done
        )
    }
}
