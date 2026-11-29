package com.postuli.app.ui.offre_detail.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.Candidature
import com.postuli.app.domain.models.Jugement
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.StatutEligibilite
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.enFrancais
import com.postuli.app.ui.candidature_list.ui_elements.BadgeStatutCandidature

/**
 * Section « Ma candidature » du détail (BF16) : le bouton « Postuler » (avec confirmation), ou le statut de la
 * candidature déjà faite. Le score envoyé est celui du juge de l'app (section 10).
 */
@Composable
fun CandidatureOffre(
    candidature: Candidature?,
    peutPostuler: Boolean,
    jugement: Jugement?,
    postulationEnCours: Boolean,
    message: String,
    onPostuler: () -> Unit,
    onVoirCandidatures: () -> Unit,
    onRemplirFormulaire: () -> Unit
) {
    var confirmer by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            candidature != null && !(candidature.syncStatus == SyncStatus.FAILED && candidature.serveurId == null) -> {
                BadgeStatutCandidature(candidature.statut)
                Text(
                    text = if (candidature.enAttenteDeCreation) {
                        "Candidature enregistrée sur le téléphone : elle partira dès que le réseau sera disponible."
                    } else {
                        "Tu as postulé à cette offre. Suis son statut dans l'onglet Candidatures."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (candidature.statut == StatutCandidature.A_ENVOYER) {
                    Button(onClick = onRemplirFormulaire, modifier = Modifier.fillMaxWidth()) {
                        Text("Remplir le formulaire officiel")
                    }
                }
                OutlinedButton(onClick = onVoirCandidatures) { Text("Voir mes candidatures") }
            }
            !peutPostuler -> Text(
                text = "Cette offre n'accepte pas de candidature en ce moment (fermée, pas encore ouverte ou date limite dépassée).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> {
                candidature?.messageErreur?.let {
                    Text("Ta candidature précédente a été refusée : $it", color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { confirmer = true },
                    enabled = !postulationEnCours,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    if (postulationEnCours) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Postuler avec mon dossier")
                    }
                }
                Text(
                    text = "Ton dossier unique est joint tel qu'il est au moment de l'envoi. " +
                        "La candidature reste « À envoyer » jusqu'à ce que tu l'envoies sur le site de l'établissement.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (message.isNotBlank()) {
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }

    if (confirmer) {
        val statut = jugement?.eligibilite?.statut
        AlertDialog(
            onDismissRequest = { confirmer = false },
            icon = { Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null) },
            title = { Text("Postuler à cette offre ?") },
            text = {
                Text(
                    buildString {
                        when (statut) {
                            StatutEligibilite.NON_ELIGIBLE -> append("Attention : d'après le juge, tu ne remplis pas toutes les conditions. ")
                            StatutEligibilite.A_COMPLETER -> append("Ton dossier est incomplet pour vérifier toutes les conditions. ")
                            StatutEligibilite.PIECES_MANQUANTES -> append("Il manque encore des pièces demandées. ")
                            else -> Unit
                        }
                        append(
                            jugement?.valeurScore?.let { "Ton score estimé (${enFrancais(it)}) sera joint. " }
                                ?: "Aucun score ne sera joint (score indisponible). "
                        )
                        append("Tu pourras suivre la candidature dans l'onglet Candidatures.")
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmer = false
                    onPostuler()
                }) { Text("Postuler") }
            },
            dismissButton = { TextButton(onClick = { confirmer = false }) { Text("Annuler") } }
        )
    }
}
