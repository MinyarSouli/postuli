package com.postuli.app.ui.dossier.ui_elements

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.runtime.Composable
import com.postuli.app.ui.EcranProvisoire

/** Onglet Dossier (provisoire) : le dossier unique arrive à la phase 11. */
@Composable
fun DossierScreen() {
    EcranProvisoire(
        titre = "Dossier",
        icone = Icons.Outlined.Folder,
        message = "Ton dossier unique (informations, parcours, pièces) arrive à la phase 11."
    )
}
