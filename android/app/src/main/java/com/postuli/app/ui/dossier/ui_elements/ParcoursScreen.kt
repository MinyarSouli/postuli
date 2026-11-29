package com.postuli.app.ui.dossier.ui_elements

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.domain.models.ChampDossier
import com.postuli.app.ui.ChampTexte
import com.postuli.app.ui.dossier.state_holder.FormulaireDossierState
import com.postuli.app.ui.dossier.state_holder.FormulaireDossierViewModel

/** Mentions proposées (code enregistré → libellé). Les codes AB et B sont ceux des formules de score. */
private val MENTIONS = listOf("P" to "Passable", "AB" to "Assez bien", "B" to "Bien", "TB" to "Très bien")

private val SESSIONS = listOf("PRINCIPALE" to "Principale", "CONTROLE" to "Contrôle")

/**
 * Parcours du dossier (BF4) : bac, licence, moyennes, mention, session, redoublements.
 * Les moyennes peuvent être pré-remplies en scannant le relevé de notes (BF26, bonus).
 */
@Composable
fun ParcoursScreen(
    onRetour: () -> Unit,
    viewModel: FormulaireDossierViewModel = hiltViewModel()
) {
    val state = viewModel.state.value

    // Vérification des moyennes lues sur le relevé (BF26) : rien ne change sans « Utiliser ces moyennes »
    state.moyennesScannees?.let { moyennes ->
        VerificationReleveDialog(
            moyennes = moyennes,
            onAppliquer = viewModel::appliquerMoyennes,
            onAnnuler = viewModel::fermerVerification
        )
    }

    FormulaireSection(
        titre = "Parcours",
        state = state,
        onRetour = onRetour,
        onEnregistrer = viewModel::enregistrer
    ) {
        TitreGroupe("Baccalauréat")
        ChampParcours(state, viewModel, ChampDossier.BAC_SECTION, "Section du bac", Icons.Outlined.Science, TypeSaisie.TEXTE)
        ChampParcours(state, viewModel, ChampDossier.BAC_ANNEE, "Année du bac", Icons.Outlined.CalendarToday, TypeSaisie.ENTIER)
        ChampParcours(state, viewModel, ChampDossier.BAC_MOYENNE, "Moyenne du bac (sur 20)", Icons.Outlined.Grade, TypeSaisie.DECIMAL)

        TitreGroupe("Licence")
        ChampParcours(state, viewModel, ChampDossier.LICENCE, "Licence", Icons.Outlined.School, TypeSaisie.TEXTE)
        ChampParcours(state, viewModel, ChampDossier.PARCOURS, "Parcours", Icons.Outlined.Route, TypeSaisie.TEXTE)
        ChampParcours(state, viewModel, ChampDossier.ETABLISSEMENT_ORIGINE, "Établissement d'origine", Icons.Outlined.AccountBalance, TypeSaisie.TEXTE)
        ChampParcours(state, viewModel, ChampDossier.ANNEE_OBTENTION, "Année d'obtention", Icons.Outlined.Event, TypeSaisie.ENTIER)

        TitreGroupe("Résultats")
        ScannerReleve(scanEnCours = state.scanEnCours, erreur = state.erreurScan, onImage = viewModel::scannerReleve)
        ChampParcours(state, viewModel, ChampDossier.MOY_L1, "Moyenne L1 (sur 20)", Icons.Outlined.Grade, TypeSaisie.DECIMAL)
        ChampParcours(state, viewModel, ChampDossier.MOY_L2, "Moyenne L2 (sur 20)", Icons.Outlined.Grade, TypeSaisie.DECIMAL)
        ChampParcours(state, viewModel, ChampDossier.MOY_L3, "Moyenne L3 (sur 20)", Icons.Outlined.Grade, TypeSaisie.DECIMAL)
        ChampMenu(
            label = "Mention",
            code = state.valeurs[ChampDossier.MENTION] ?: "",
            options = MENTIONS,
            onChoix = { viewModel.onValeurChange(ChampDossier.MENTION, it) },
            erreur = state.erreurs[ChampDossier.MENTION],
            icone = Icons.Outlined.EmojiEvents
        )
        ChampMenu(
            label = "Session",
            code = state.valeurs[ChampDossier.SESSION] ?: "",
            options = SESSIONS,
            onChoix = { viewModel.onValeurChange(ChampDossier.SESSION, it) },
            erreur = state.erreurs[ChampDossier.SESSION],
            icone = Icons.Outlined.Event
        )
        ChampParcours(state, viewModel, ChampDossier.NB_REDOUBLEMENTS, "Nombre de redoublements", Icons.Outlined.Replay, TypeSaisie.ENTIER)
    }
}

private enum class TypeSaisie { TEXTE, ENTIER, DECIMAL }

@Composable
private fun ChampParcours(
    state: FormulaireDossierState,
    viewModel: FormulaireDossierViewModel,
    champ: ChampDossier,
    label: String,
    icone: ImageVector,
    saisie: TypeSaisie
) {
    ChampTexte(
        valeur = state.valeurs[champ] ?: "",
        onValeurChange = { viewModel.onValeurChange(champ, it) },
        label = label,
        icone = icone,
        erreur = state.erreurs[champ],
        keyboardType = when (saisie) {
            TypeSaisie.TEXTE -> KeyboardType.Text
            TypeSaisie.ENTIER -> KeyboardType.Number
            TypeSaisie.DECIMAL -> KeyboardType.Decimal
        },
        capitalisation = if (saisie == TypeSaisie.TEXTE) KeyboardCapitalization.Sentences else KeyboardCapitalization.None
    )
}
