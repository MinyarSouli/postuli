package com.postuli.app.ui.dossier.ui_elements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.Completude
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.ui.offre_list.ui_elements.Badge

/** Éléments communs aux écrans du dossier : complétude, état de l'envoi, cartes de section, badges. */

/** Carte de complétude (BF7) : anneau du pourcentage et éléments manquants. */
@Composable
fun CarteCompletude(completude: Completude) {
    val manquants = completude.champsManquants.map { it.libelle } + completude.piecesManquantes.map { it.libelle }
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(76.dp)) {
                CircularProgressIndicator(
                    progress = { completude.pourcentage / 100f },
                    modifier = Modifier.size(76.dp),
                    strokeWidth = 8.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "${completude.pourcentage} %",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (completude.estComplet) "Dossier complet" else "Complétude du dossier",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        manquants.isEmpty() -> "Toutes les informations et pièces obligatoires sont là."
                        manquants.size <= 3 -> "Il manque : ${manquants.joinToString(", ")}."
                        else -> "Il manque : ${manquants.take(3).joinToString(", ")} et ${manquants.size - 3} autre(s)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

/**
 * État de l'envoi au serveur : refusé (rouge), en attente (ambre) ou envoyé (vert discret).
 * [message] : message du serveur pour un refus.
 */
@Composable
fun CarteEnvoi(statut: SyncStatus, message: String?) {
    val (icone, titre, texte) = when (statut) {
        SyncStatus.FAILED -> Triple(
            Icons.Outlined.ErrorOutline,
            "Envoi refusé par le serveur",
            message ?: "Corrige les informations signalées puis enregistre à nouveau."
        )
        SyncStatus.PENDING -> Triple(
            Icons.Outlined.CloudUpload,
            "Enregistré sur le téléphone · en attente d'envoi",
            "L'envoi se fera tout seul dès que le réseau sera disponible, même si l'app est fermée."
        )
        SyncStatus.SYNCED -> Triple(
            Icons.Outlined.CloudDone,
            "Dossier envoyé",
            "Le serveur a la même version que ton téléphone."
        )
    }
    val (fond, contenu) = couleursStatut(statut)
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = fond, contentColor = contenu),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icone, contentDescription = null)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(titre, style = MaterialTheme.typography.titleSmall)
                Text(texte, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Carte qui ouvre une section du dossier (informations, parcours, pièces, préférences). */
@Composable
fun CarteSection(
    icone: ImageVector,
    titre: String,
    resume: String,
    onClick: () -> Unit,
    badge: (@Composable () -> Unit)? = null
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titre, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(resume, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                badge?.invoke()
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Badge de l'état d'envoi d'une pièce. */
@Composable
fun BadgeEnvoi(statut: SyncStatus) {
    val (fond, texte) = couleursStatut(statut)
    Badge(
        texte = when (statut) {
            SyncStatus.SYNCED -> "Envoyée"
            SyncStatus.PENDING -> "En attente d'envoi"
            SyncStatus.FAILED -> "Refusée"
        },
        couleurFond = fond,
        couleurTexte = texte
    )
}

/** Badge d'une pièce absente (rouge si obligatoire, gris si facultative). */
@Composable
fun BadgeManquante(obligatoire: Boolean) {
    Badge(
        texte = if (obligatoire) "Manquante" else "Facultative",
        couleurFond = if (obligatoire) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
        couleurTexte = if (obligatoire) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Couleurs des états : refusé = rouge, en attente = ambre (accent), envoyé = bleu (couleur principale). */
@Composable
private fun couleursStatut(statut: SyncStatus): Pair<Color, Color> = when (statut) {
    SyncStatus.FAILED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    SyncStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    SyncStatus.SYNCED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
}

/** Taille lisible : « 245 Ko », « 1,2 Mo ». */
fun tailleLisible(octets: Long): String = when {
    octets < 1024 * 1024 -> "${(octets + 1023) / 1024} Ko"
    else -> String.format(java.util.Locale.FRANCE, "%.1f Mo", octets / (1024.0 * 1024.0))
}
