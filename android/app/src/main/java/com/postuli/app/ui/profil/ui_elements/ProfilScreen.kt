package com.postuli.app.ui.profil.ui_elements

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.postuli.app.BuildConfig
import com.postuli.app.domain.models.Etudiant
import com.postuli.app.ui.profil.state_holder.ProfilViewModel

/**
 * Onglet Profil : l'étudiante connectée, « Vérifier maintenant » (nouvelles offres, correctif 03)
 * et le bouton « Se déconnecter » (BF2).
 */
@Composable
fun ProfilScreen(
    onDeconnecte: () -> Unit,
    onChoisirDomaines: () -> Unit,
    viewModel: ProfilViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    val contexte = LocalContext.current
    // Au retour des réglages, l'autorisation a peut-être changé : on la relit à chaque reprise de l'écran
    LifecycleResumeEffect(Unit) {
        viewModel.verifierNotifications()
        onPauseOrDispose { }
    }
    var confirmerDeconnexion by rememberSaveable { mutableStateOf(false) }

    val deconnecte = rememberUpdatedState(onDeconnecte)
    LaunchedEffect(state.estDeconnecte) {
        if (state.estDeconnecte) deconnecte.value()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        state.etudiant?.let { etudiant ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Profil",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(24.dp))
                Avatar(etudiant)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "${etudiant.prenom} ${etudiant.nom}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LigneInfo(icone = Icons.Outlined.Email, libelle = "Email", valeur = etudiant.email)
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    LigneInfo(icone = Icons.Outlined.School, libelle = "Compte", valeur = libelleRole(etudiant.role))
                }
                Spacer(modifier = Modifier.height(24.dp))

                // Correctif 07 (debug) : pourquoi une notification pourrait ne pas arriver
                if (BuildConfig.DEBUG) {
                    EtatNotifications(
                        autorisees = state.notificationsAutorisees,
                        domaines = state.domainesSuivis,
                        onOuvrirReglages = { contexte.startActivity(reglagesNotifications(contexte)) },
                        onChoisirDomaines = onChoisirDomaines
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Sans attendre la vérification automatique (30 s app ouverte, 15 min en arrière-plan)
                OutlinedButton(
                    onClick = viewModel::verifierMaintenant,
                    enabled = !state.verificationEnCours,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (state.verificationEnCours) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Vérifier maintenant", style = MaterialTheme.typography.titleMedium)
                }
                if (state.messageVerification.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.messageVerification,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = { confirmerDeconnexion = true },
                    enabled = !state.isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Se déconnecter", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Chargement et erreur affichés en dehors du ?.let (correction par rapport à CoinDetailScreen)
        if (state.error.isNotBlank()) {
            Text(
                text = state.error,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
            )
        }
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }

    if (confirmerDeconnexion) {
        AlertDialog(
            onDismissRequest = { confirmerDeconnexion = false },
            icon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null) },
            title = { Text("Se déconnecter ?") },
            text = {
                Text(
                    if (state.modificationsEnAttente) {
                        "Des modifications (dossier ou candidatures) ne sont pas encore envoyées, ou ont été refusées " +
                            "par le serveur : elles seront perdues. Connecte-toi à Internet et attends l'envoi " +
                            "(ou corrige ce qui a été refusé) pour les garder."
                    } else {
                        "Tu devras saisir ton email et ton mot de passe pour revenir. " +
                            "Ton dossier et tes candidatures seront effacés du téléphone (ils restent sur le serveur)."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmerDeconnexion = false
                    viewModel.seDeconnecter()
                }) {
                    Text("Se déconnecter")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmerDeconnexion = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

/** Cercle bleu avec les initiales de l'étudiante. */
@Composable
private fun Avatar(etudiant: Etudiant) {
    val initiales = listOf(etudiant.prenom, etudiant.nom)
        .mapNotNull { it.trim().firstOrNull()?.uppercaseChar() }
        .joinToString("")
    Box(
        modifier = Modifier
            .size(96.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initiales,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Composable
private fun LigneInfo(icone: ImageVector, libelle: String, valeur: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(
                text = libelle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valeur,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** Libellé lisible du rôle reçu du serveur. */
private fun libelleRole(role: String): String = when (role) {
    "ADMIN" -> "Administrateur"
    "ETUDIANT" -> "Étudiant"
    else -> role
}

/** Réglages des notifications de Postuli (Android 8+ : directement la page de l'app). */
private fun reglagesNotifications(contexte: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, contexte.packageName)

/**
 * Carte « Notifications » (debug, correctif 07) : autorisées ou bloquées (bouton vers les réglages), et domaines
 * suivis (sans domaine, aucune nouvelle offre n'est notifiée : bouton vers les préférences).
 */
@Composable
private fun EtatNotifications(
    autorisees: Boolean?,
    domaines: List<String>?,
    onOuvrirReglages: () -> Unit,
    onChoisirDomaines: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (autorisees == false) Icons.Outlined.NotificationsOff else Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = if (autorisees == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = when (autorisees) {
                        true -> "Notifications : autorisées"
                        false -> "Notifications : bloquées"
                        null -> "Notifications : vérification…"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                if (autorisees == false) {
                    TextButton(onClick = onOuvrirReglages) { Text("Ouvrir les réglages") }
                }
            }
            if (domaines != null) {
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (domaines.isEmpty()) {
                            "Domaines suivis : aucun (aucune nouvelle offre ne sera notifiée)"
                        } else {
                            "Domaines suivis : " + domaines.joinToString(", ")
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (domaines.isEmpty()) {
                        TextButton(onClick = onChoisirDomaines) { Text("Choisir") }
                    }
                }
            }
        }
    }
}
