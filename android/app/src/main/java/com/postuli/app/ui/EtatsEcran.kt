package com.postuli.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant

/**
 * États communs à tous les écrans qui chargent des données : erreur avec « Réessayer », liste vide,
 * bandeau « Hors ligne » et date de mise à jour du cache.
 * L'erreur et la liste vide sont posées au centre de l'écran, en dehors du contenu (comme le loader de Crypto).
 */
@Composable
fun EtatErreur(
    message: String,
    onReessayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    EtatCentre(
        icone = Icons.Outlined.CloudOff,
        couleurFond = MaterialTheme.colorScheme.errorContainer,
        couleurIcone = MaterialTheme.colorScheme.onErrorContainer,
        titre = "Oups, ça n'a pas marché",
        message = message,
        modifier = modifier
    ) {
        Button(onClick = onReessayer) {
            Icon(Icons.Outlined.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Réessayer")
        }
        // Correctif 04 : le PC a peut-être changé d'adresse ; une fois trouvé, on réessaie tout seul
        if (estServeurInjoignable(message)) {
            Spacer(modifier = Modifier.height(8.dp))
            BoutonRechercherServeur(onTrouve = onReessayer)
        }
    }
}

@Composable
fun EtatVide(
    icone: ImageVector,
    titre: String,
    message: String,
    modifier: Modifier = Modifier,
    libelleAction: String? = null,
    onAction: () -> Unit = {}
) {
    EtatCentre(
        icone = icone,
        couleurFond = MaterialTheme.colorScheme.primaryContainer,
        couleurIcone = MaterialTheme.colorScheme.onPrimaryContainer,
        titre = titre,
        message = message,
        modifier = modifier
    ) {
        if (libelleAction != null) {
            OutlinedButton(onClick = onAction) {
                Text(libelleAction)
            }
        }
    }
}

@Composable
private fun EtatCentre(
    icone: ImageVector,
    couleurFond: Color,
    couleurIcone: Color,
    titre: String,
    message: String,
    modifier: Modifier,
    action: @Composable () -> Unit
) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(couleurFond, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icone, contentDescription = null, tint = couleurIcone, modifier = Modifier.size(40.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = titre,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        action()
    }
}

/**
 * Bandeau affiché quand la mise à jour a échoué mais que le cache est montré :
 * « Hors ligne · mis à jour il y a X ». Le toucher relance la mise à jour.
 */
@Composable
fun BandeauHorsLigne(
    misAJourLe: Instant,
    onReessayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.shapes.medium)
            .clickable(onClick = onReessayer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.CloudOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Hors ligne · mis à jour ${ilYA(misAJourLe)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.Outlined.Refresh,
            contentDescription = "Réessayer",
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Bandeau affiché sur les écrans de saisie (formulaires du dossier, pièces) quand le téléphone n'a pas de réseau :
 * l'étudiante sait qu'elle peut continuer, et que l'envoi se fera tout seul.
 */
@Composable
fun BandeauEnregistrementLocal(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.shapes.medium)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.CloudOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Hors ligne : tes changements sont enregistrés sur le téléphone et seront envoyés au retour du réseau.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer
        )
    }
}

/**
 * Faut-il montrer « Hors ligne » à la place de « Mis à jour il y a X » ? Oui si le téléphone n'a pas de réseau,
 * ou si la dernière mise à jour a échoué (réseau présent mais serveur injoignable).
 */
fun estHorsLigne(reseauDisponible: Boolean, erreurMiseAJour: String): Boolean =
    !reseauDisponible || erreurMiseAJour.isNotBlank()

/**
 * Au retour du réseau, relancer la mise à jour qui a échoué (le bandeau disparaît alors tout seul).
 * Sans échec, rien à faire : la règle des 6 h continue de s'appliquer.
 */
fun reessayerAuRetourDuReseau(reseauAvant: Boolean, reseauMaintenant: Boolean, erreurMiseAJour: String): Boolean =
    !reseauAvant && reseauMaintenant && erreurMiseAJour.isNotBlank()

/** Petite ligne discrète « Mis à jour il y a X » (fraîcheur des données, section 3 du cahier des charges). */
@Composable
fun LigneMiseAJour(misAJourLe: Instant, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Outlined.CloudDone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Mis à jour ${ilYA(misAJourLe)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** « à l'instant », « il y a 5 min », « il y a 3 h », « il y a 2 j ». */
fun ilYA(moment: Instant, maintenant: Instant = Instant.now()): String {
    val minutes = Duration.between(moment, maintenant).toMinutes().coerceAtLeast(0)
    return when {
        minutes < 1 -> "à l'instant"
        minutes < 60 -> "il y a $minutes min"
        minutes < 24 * 60 -> "il y a ${minutes / 60} h"
        else -> "il y a ${minutes / (24 * 60)} j"
    }
}
