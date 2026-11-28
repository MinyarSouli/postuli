package com.postuli.app.ui.profil.ui_elements

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.Composable
import com.postuli.app.ui.EcranProvisoire

/** Onglet Profil (provisoire) : le compte et la déconnexion arrivent à la phase 8. */
@Composable
fun ProfilScreen() {
    EcranProvisoire(
        titre = "Profil",
        icone = Icons.Outlined.Person,
        message = "Ton compte et la déconnexion arrivent à la phase 8."
    )
}
