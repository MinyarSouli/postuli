package com.postuli.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** Un onglet de la barre du bas : sa route, son texte, et son icône (pleine quand il est sélectionné). */
private data class Onglet(
    val screen: Screen,
    val titre: String,
    val iconeSelectionnee: ImageVector,
    val icone: ImageVector
)

private val ONGLETS = listOf(
    Onglet(Screen.OffreListScreen, "Offres", Icons.Filled.School, Icons.Outlined.School),
    Onglet(Screen.DossierScreen, "Dossier", Icons.Filled.Folder, Icons.Outlined.Folder),
    Onglet(Screen.CandidatureListScreen, "Candidatures", Icons.Filled.Work, Icons.Outlined.Work),
    Onglet(Screen.ProfilScreen, "Profil", Icons.Filled.Person, Icons.Outlined.Person)
)

/** La barre n'apparaît que sur les 4 écrans principaux (pas sur le démarrage, ni plus tard sur la connexion). */
fun afficherBarreDuBas(routeActuelle: String?): Boolean =
    ONGLETS.any { it.screen.route == routeActuelle }

/**
 * Barre de navigation du bas (Offres, Dossier, Candidatures, Profil).
 * Elle ne navigue pas elle-même : elle signale l'onglet touché à MainActivity, qui tient le NavController.
 */
@Composable
fun PostuliBottomBar(
    routeActuelle: String?,
    onOngletClick: (route: String) -> Unit
) {
    NavigationBar {
        ONGLETS.forEach { onglet ->
            val selectionne = onglet.screen.route == routeActuelle
            NavigationBarItem(
                selected = selectionne,
                onClick = { onOngletClick(onglet.screen.route) },
                icon = {
                    Icon(
                        imageVector = if (selectionne) onglet.iconeSelectionnee else onglet.icone,
                        contentDescription = null
                    )
                },
                label = { Text(onglet.titre) }
            )
        }
    }
}
