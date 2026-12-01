package com.postuli.app.ui.candidature_list.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.Candidature
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.ui.BadgeEcheance
import com.postuli.app.ui.BadgeScore
import com.postuli.app.ui.BadgeStatutCandidature
import com.postuli.app.ui.enFrancais

/**
 * Carte d'une candidature : statut confirmé par le serveur, échéance, score envoyé, état de la synchronisation,
 * et les actions permises par la section 10 (« J'ai envoyé ma candidature », puis mise à jour du statut).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CandidatureListItem(
    candidature: Candidature,
    onOuvrirOffre: () -> Unit,
    onDeclarerEnvoi: () -> Unit,
    onRemplirFormulaire: () -> Unit,
    onChangerStatut: (StatutCandidature) -> Unit,
    onRetirer: () -> Unit
) {
    Card(
        onClick = onOuvrirOffre,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BadgeStatutCandidature(candidature.statut)
                if (candidature.statut == StatutCandidature.A_ENVOYER) BadgeEcheance(candidature.dateLimite)
                candidature.scoreCalcule?.let { BadgeScore(it) }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = candidature.offreTitre,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = candidature.etablissement,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = listOfNotNull(
                    candidature.dateLimite?.let { "Date limite : ${it.enFrancais()}" },
                    candidature.dateEnvoi?.let { "Envoyée le ${it.enFrancais()}" },
                    // Correctif 06 : décision de l'établissement et numéro de dossier du faux site
                    candidature.dateDecision?.let { "${candidature.statut.libelle} le ${it.enFrancais()}" },
                    candidature.numeroDossier?.let { "dossier $it" }
                ).joinToString(" · ").ifEmpty { "Date limite non précisée" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            EtatSynchronisation(candidature)
            Spacer(modifier = Modifier.height(12.dp))
            Actions(candidature, onDeclarerEnvoi, onRemplirFormulaire, onChangerStatut, onRetirer)
        }
    }
}

/** Ce qui attend encore le serveur, ou ce qu'il a refusé. Rien n'est montré comme acquis avant sa réponse. */
@Composable
private fun EtatSynchronisation(candidature: Candidature) {
    val (icone, texte, couleur) = when {
        candidature.syncStatus == SyncStatus.FAILED -> Triple(
            Icons.Outlined.ErrorOutline,
            candidature.messageErreur ?: "Refusée par le serveur.",
            MaterialTheme.colorScheme.error
        )
        candidature.enAttenteDeCreation -> Triple(
            Icons.Outlined.CloudUpload,
            "Enregistrée sur le téléphone · en attente d'envoi au serveur",
            MaterialTheme.colorScheme.tertiary
        )
        candidature.statutDemande != null -> Triple(
            Icons.Outlined.CloudUpload,
            "« ${candidature.statutDemande.libelle} » en attente de confirmation du serveur",
            MaterialTheme.colorScheme.tertiary
        )
        else -> return
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icone, contentDescription = null, tint = couleur, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(texte, style = MaterialTheme.typography.bodySmall, color = couleur)
    }
}

// FlowRow fait encore partie des API « expérimentales » de Compose : son usage doit être accepté explicitement
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Actions(
    candidature: Candidature,
    onDeclarerEnvoi: () -> Unit,
    onRemplirFormulaire: () -> Unit,
    onChangerStatut: (StatutCandidature) -> Unit,
    onRetirer: () -> Unit
) {
    // Création refusée par le serveur : seule action possible, la retirer
    if (candidature.syncStatus == SyncStatus.FAILED && candidature.serveurId == null) {
        TextButton(onClick = onRetirer) { Text("Retirer de mes candidatures") }
        return
    }
    val statut = candidature.statut
    when {
        statut == StatutCandidature.A_ENVOYER -> {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Pré-remplir le formulaire officiel (BF24), ou envoi automatique sur le faux site (BF25)
                Button(onClick = onRemplirFormulaire) {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Remplir le formulaire")
                }
                OutlinedButton(onClick = onDeclarerEnvoi) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("J'ai envoyé")
                }
            }
        }
        !statut.estFinal -> {
            var ouvert by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { ouvert = true }) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mettre à jour le statut")
                }
                DropdownMenu(expanded = ouvert, onDismissRequest = { ouvert = false }) {
                    statut.transitionsEtudiante.forEach { cible ->
                        DropdownMenuItem(
                            text = { Text(cible.libelle) },
                            onClick = {
                                ouvert = false
                                onChangerStatut(cible)
                            }
                        )
                    }
                }
            }
        }
        else -> {
            Text(
                text = if (statut == StatutCandidature.ACCEPTEE) "Félicitations ! Statut final." else "Statut final.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
