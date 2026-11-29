package com.postuli.app.ui.offre_list.ui_elements

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAddCheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.OffreJugee
import com.postuli.app.domain.models.enFrancais

/**
 * Candidature groupée (BF17) : choisir un domaine, voir les offres concernées (conditions remplies selon le juge,
 * ouvertes, pas encore postulées), puis confirmer. [parDomaine] : domaine → offres.
 */
@Composable
fun CandidatureGroupeeDialog(
    parDomaine: Map<String, List<OffreJugee>>,
    onConfirmer: (String) -> Unit,
    onFermer: () -> Unit
) {
    var domaine by rememberSaveable { mutableStateOf(parDomaine.keys.firstOrNull()) }
    val offres = domaine?.let { parDomaine[it] }.orEmpty()

    AlertDialog(
        onDismissRequest = onFermer,
        icon = { Icon(Icons.AutoMirrored.Outlined.PlaylistAddCheck, contentDescription = null) },
        title = { Text("Postuler en groupe") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Postule en une fois à toutes les offres d'un domaine dont tu remplis les conditions.",
                    style = MaterialTheme.typography.bodyMedium
                )
                parDomaine.forEach { (nom, liste) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { domaine = nom }
                    ) {
                        RadioButton(selected = nom == domaine, onClick = { domaine = nom })
                        Text("${nom.replaceFirstChar(Char::uppercase)} (${liste.size})")
                    }
                }
                HorizontalDivider()
                offres.forEach { offreJugee ->
                    val score = offreJugee.jugement?.valeurScore?.let { " · score ${enFrancais(it)}" }.orEmpty()
                    Text(
                        text = "• ${offreJugee.offre.titre} — ${offreJugee.offre.etablissement.nom}$score",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { domaine?.let(onConfirmer) },
                enabled = offres.isNotEmpty()
            ) { Text(if (offres.size == 1) "Postuler à 1 offre" else "Postuler à ${offres.size} offres") }
        },
        dismissButton = { TextButton(onClick = onFermer) { Text("Annuler") } }
    )
}
