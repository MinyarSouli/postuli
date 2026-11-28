package com.postuli.app.ui.offre_list.ui_elements

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.School
import androidx.compose.runtime.Composable
import com.postuli.app.ui.EcranProvisoire

/** Onglet Offres (provisoire) : la liste des offres arrive à la phase 9. */
@Composable
fun OffreListScreen() {
    EcranProvisoire(
        titre = "Offres",
        icone = Icons.Outlined.School,
        message = "Les offres de mastère et de cycle ingénieur arrivent à la phase 9."
    )
}
