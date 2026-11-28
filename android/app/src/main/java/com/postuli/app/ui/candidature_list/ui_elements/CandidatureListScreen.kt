package com.postuli.app.ui.candidature_list.ui_elements

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Work
import androidx.compose.runtime.Composable
import com.postuli.app.ui.EcranProvisoire

/** Onglet Candidatures (provisoire) : le suivi des candidatures arrive à la phase 13. */
@Composable
fun CandidatureListScreen() {
    EcranProvisoire(
        titre = "Candidatures",
        icone = Icons.Outlined.Work,
        message = "Le suivi de tes candidatures arrive à la phase 13."
    )
}
