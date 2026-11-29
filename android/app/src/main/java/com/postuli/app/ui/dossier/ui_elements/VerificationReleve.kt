package com.postuli.app.ui.dossier.ui_elements

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.postuli.app.domain.models.MoyennesReleve
import com.postuli.app.domain.models.enFrancais
import java.io.File

/**
 * « Scanner mon relevé » (BF26) : prendre une photo du relevé ou choisir une image ; le texte est lu sur le téléphone
 * (ML Kit, sans Internet) et les moyennes trouvées sont proposées dans l'écran de vérification.
 */
@Composable
fun ScannerReleve(scanEnCours: Boolean, erreur: String, onImage: (String) -> Unit) {
    val context = LocalContext.current
    var menuOuvert by remember { mutableStateOf(false) }
    // Adresse de la photo en cours (gardée si l'écran est recréé pendant que l'appareil photo est ouvert)
    var photoEnCours by rememberSaveable { mutableStateOf<String?>(null) }

    val appareilPhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { reussi ->
        val uri = photoEnCours
        if (reussi && uri != null) onImage(uri)
        photoEnCours = null
    }
    val galerie = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImage(uri.toString())
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Gagne du temps : scanne ton relevé de notes, l'app y cherche tes moyennes. Tu vérifies avant tout enregistrement.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    FilledTonalButton(onClick = { menuOuvert = true }, enabled = !scanEnCours) {
                        Icon(Icons.Outlined.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scanner mon relevé")
                    }
                    DropdownMenu(expanded = menuOuvert, onDismissRequest = { menuOuvert = false }) {
                        DropdownMenuItem(
                            text = { Text("Prendre une photo") },
                            leadingIcon = { Icon(Icons.Outlined.PhotoCamera, contentDescription = null) },
                            onClick = {
                                menuOuvert = false
                                val uri = nouvellePhoto(context)
                                photoEnCours = uri.toString()
                                appareilPhoto.launch(uri)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Choisir une image") },
                            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                            onClick = {
                                menuOuvert = false
                                galerie.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }
                }
                if (scanEnCours) {
                    Spacer(modifier = Modifier.width(12.dp))
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Lecture…", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (erreur.isNotBlank()) {
                Text(erreur, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/**
 * Écran de vérification : les moyennes trouvées, modifiables. « Utiliser ces moyennes » remplit seulement les champs
 * du formulaire ; l'enregistrement reste à faire avec « Enregistrer ».
 */
@Composable
fun VerificationReleveDialog(
    moyennes: MoyennesReleve,
    onAppliquer: (String, String, String) -> Unit,
    onAnnuler: () -> Unit
) {
    var l1 by rememberSaveable { mutableStateOf(moyennes.moyL1?.let { enFrancais(it) }.orEmpty()) }
    var l2 by rememberSaveable { mutableStateOf(moyennes.moyL2?.let { enFrancais(it) }.orEmpty()) }
    var l3 by rememberSaveable { mutableStateOf(moyennes.moyL3?.let { enFrancais(it) }.orEmpty()) }

    AlertDialog(
        onDismissRequest = onAnnuler,
        icon = { Icon(Icons.Outlined.DocumentScanner, contentDescription = null) },
        title = { Text("Vérifie les moyennes lues") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Compare avec ton relevé et corrige si besoin. Une case vide ne change pas ton dossier.",
                    style = MaterialTheme.typography.bodySmall
                )
                ChampMoyenne("Moyenne L1", l1, trouvee = moyennes.moyL1 != null) { l1 = it }
                ChampMoyenne("Moyenne L2", l2, trouvee = moyennes.moyL2 != null) { l2 = it }
                ChampMoyenne("Moyenne L3", l3, trouvee = moyennes.moyL3 != null) { l3 = it }
            }
        },
        confirmButton = { TextButton(onClick = { onAppliquer(l1, l2, l3) }) { Text("Utiliser ces moyennes") } },
        dismissButton = { TextButton(onClick = onAnnuler) { Text("Annuler") } }
    )
}

@Composable
private fun ChampMoyenne(label: String, valeur: String, trouvee: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = valeur,
        onValueChange = onChange,
        label = { Text(label) },
        supportingText = { Text(if (trouvee) "Lue sur le relevé" else "Non trouvée") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

/** Fichier vide dans le cache de l'app, où l'appareil photo écrit la photo (partagé par le FileProvider du manifeste). */
private fun nouvellePhoto(context: Context): Uri {
    val dossier = File(context.cacheDir, "releves").apply { mkdirs() }
    val fichier = File(dossier, "releve-${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fichiers", fichier)
}
