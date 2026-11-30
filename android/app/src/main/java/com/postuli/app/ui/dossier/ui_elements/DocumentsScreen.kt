package com.postuli.app.ui.dossier.ui_elements

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.domain.models.Document
import com.postuli.app.domain.models.FormatFichier
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.TypeDocument
import com.postuli.app.ui.BandeauEnregistrementLocal
import com.postuli.app.ui.BandeauErreur
import com.postuli.app.ui.EtatVide
import com.postuli.app.ui.dossier.state_holder.DocumentsViewModel

/**
 * Pièces du dossier (BF5) : une carte par pièce, avec son état d'envoi.
 * « Choisir » ouvre le sélecteur de fichiers d'Android, limité aux formats acceptés pour cette pièce ;
 * le fichier est copié dans l'app puis envoyé au serveur dès que le réseau est disponible.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(
    onRetour: () -> Unit,
    viewModel: DocumentsViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    // Pièce pour laquelle le sélecteur est ouvert (gardée si l'écran est recréé pendant le choix)
    var typeChoisi by rememberSaveable { mutableStateOf<String?>(null) }
    var typeASupprimer by rememberSaveable { mutableStateOf<String?>(null) }

    val selecteur = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val type = TypeDocument.depuis(typeChoisi)
        if (uri != null && type != null) viewModel.ajouter(type, uri.toString())
        typeChoisi = null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Pièces du dossier") },
            navigationIcon = {
                IconButton(onClick = onRetour) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                }
            }
        )
        Box(modifier = Modifier.fillMaxSize()) {
            if (state.dossierDisponible) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "5 Mo maximum par fichier. Les pièces sont envoyées automatiquement dès que le réseau est disponible.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!state.reseauDisponible) {
                        item { BandeauEnregistrementLocal() }
                    }
                    if (state.error.isNotBlank()) {
                        item { BandeauErreur(message = state.error) }
                    }
                    items(TypeDocument.entries, key = { it.name }) { type ->
                        CartePiece(
                            type = type,
                            document = state.documents[type],
                            enCours = state.typeEnCours == type,
                            onChoisir = {
                                viewModel.effacerErreur()
                                typeChoisi = type.name
                                selecteur.launch(type.formats.map { it.typeMime }.toTypedArray())
                            },
                            onSupprimer = { typeASupprimer = type.name }
                        )
                    }
                }
            }
            // États hors du contenu
            if (!state.cacheLu) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (!state.dossierDisponible) {
                EtatVide(
                    icone = Icons.Outlined.CloudOff,
                    titre = "Dossier indisponible",
                    message = "Ton dossier n'a pas encore été téléchargé : ouvre l'onglet Dossier avec Internet.",
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }

    TypeDocument.depuis(typeASupprimer)?.let { type ->
        AlertDialog(
            onDismissRequest = { typeASupprimer = null },
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
            title = { Text("Supprimer cette pièce ?") },
            text = { Text("« ${type.libelle} » sera retirée de ton dossier, sur le téléphone et sur le serveur.") },
            confirmButton = {
                TextButton(onClick = {
                    typeASupprimer = null
                    viewModel.supprimer(type)
                }) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { typeASupprimer = null }) { Text("Annuler") }
            }
        )
    }
}

@Composable
private fun CartePiece(
    type: TypeDocument,
    document: Document?,
    enCours: Boolean,
    onChoisir: () -> Unit,
    onSupprimer: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (FormatFichier.PDF in type.formats) Icons.Outlined.Description else Icons.Outlined.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(type.libelle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = type.formatsAcceptes + if (type.obligatoire) " · obligatoire" else " · facultative",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (document == null) BadgeManquante(type.obligatoire) else BadgeEnvoi(document.syncStatus)
            }
            document?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${it.nomFichier} · ${tailleLisible(it.taille)}" +
                        if (!it.surLeTelephone) " · sur le serveur" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (it.syncStatus == SyncStatus.FAILED && it.messageErreur != null) {
                    Text(
                        text = it.messageErreur,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = onChoisir, enabled = !enCours) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (document == null) "Choisir un fichier" else "Remplacer")
                }
                Spacer(modifier = Modifier.weight(1f))
                if (enCours) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else if (document != null) {
                    IconButton(onClick = onSupprimer) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
