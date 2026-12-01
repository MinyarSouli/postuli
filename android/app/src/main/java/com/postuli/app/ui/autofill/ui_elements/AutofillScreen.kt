package com.postuli.app.ui.autofill.ui_elements

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.ui.EtatErreur
import com.postuli.app.ui.EtatVide
import com.postuli.app.ui.autofill.state_holder.AutofillViewModel

/**
 * Remplissage semi-automatique (BF24) : le formulaire officiel s'ouvre dans une WebView et ses champs sont
 * pré-remplis depuis le dossier ; l'étudiante vérifie et envoie ELLE-MÊME, puis touche « J'ai envoyé ma candidature ».
 * Sur le faux site seulement, le serveur peut aussi tout envoyer automatiquement (BF25).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutofillScreen(
    onRetour: () -> Unit,
    viewModel: AutofillViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    val retour by rememberUpdatedState(onRetour)
    var confirmerDeclaration by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.termine) {
        if (state.termine) retour()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Remplir le formulaire") },
            navigationIcon = {
                IconButton(onClick = onRetour) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour") }
            }
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            state.formulaire?.let { pret ->
                Column(modifier = Modifier.fillMaxSize()) {
                    BandeauInformation(
                        when {
                            // Correctif 07 : la page de confirmation du site a été lue
                            state.numeroDossierLu != null -> "Candidature reçue par l'établissement " +
                                "(dossier n° ${state.numeroDossierLu}). Touche « J'ai envoyé ma candidature » pour la suivre."
                            state.champsRemplis == null -> "Chargement du formulaire officiel…"
                            state.champsRemplis == 0 -> "Aucun champ reconnu sur cette page : remplis-la toi-même."
                            else -> "${state.champsRemplis} champ(s) pré-rempli(s) depuis ton dossier. Vérifie chaque champ, " +
                                "ajoute ce qui manque, puis envoie toi-même le formulaire."
                        }
                    )
                    FormulaireWeb(
                        url = pret.formulaire.url,
                        script = scriptRemplissage(pret.valeurs),
                        onChampsRemplis = viewModel::onChampsRemplis,
                        onPageChargee = viewModel::onPageChargee,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
            // États hors du contenu
            if (state.formulaire == null) {
                when {
                    state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    // Impossible par nature hors ligne : la page de l'établissement est sur Internet.
                    // Le formulaire se recharge tout seul au retour du réseau (AutofillViewModel.observerReseau).
                    !state.reseauDisponible -> EtatVide(
                        icone = Icons.Outlined.CloudOff,
                        titre = "Formulaire en ligne",
                        message = "Le formulaire officiel est une page Internet : il faut du réseau pour l'ouvrir et le " +
                            "remplir. Il s'ouvrira tout seul au retour du réseau. Si tu as déjà envoyé ta candidature, " +
                            "déclare-le dans l'onglet Candidatures (« J'ai envoyé ma candidature »), même hors ligne.",
                        modifier = Modifier.align(Alignment.Center)
                    )
                    state.error.isNotBlank() -> EtatErreur(
                        message = state.error,
                        onReessayer = viewModel::reessayer,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
        state.formulaire?.let { pret ->
            Actions(
                peutEnvoyer = state.candidature?.statut == StatutCandidature.A_ENVOYER && state.candidature.statutDemande == null,
                envoiAutomatique = pret.formulaire.envoiAutomatique,
                envoiEnCours = state.envoiEnCours,
                message = state.message,
                onEnvoiAutomatique = viewModel::envoyerAutomatiquement,
                onDeclarer = { confirmerDeclaration = true }
            )
        }
    }

    if (confirmerDeclaration) {
        AlertDialog(
            onDismissRequest = { confirmerDeclaration = false },
            icon = { Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null) },
            title = { Text("As-tu envoyé le formulaire ?") },
            text = {
                Text(
                    state.numeroDossierLu?.let {
                        "Le site a confirmé la réception (dossier n° $it). Ce numéro sera gardé avec ta candidature : " +
                            "la décision de l'établissement pourra s'y afficher toute seule."
                    } ?: "Confirme seulement si tu as touché le bouton d'envoi du site et vu sa confirmation."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmerDeclaration = false
                    viewModel.declarerEnvoi()
                }) { Text("Oui, envoyé") }
            },
            dismissButton = { TextButton(onClick = { confirmerDeclaration = false }) { Text("Pas encore") } }
        )
    }
}

@Composable
private fun BandeauInformation(texte: String) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(modifier = Modifier.width(10.dp))
            Text(texte, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

/** La page officielle ; à chaque chargement, le script de pré-remplissage est exécuté et renvoie le nombre de champs. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun FormulaireWeb(
    url: String,
    script: String,
    onChampsRemplis: (Int) -> Unit,
    onPageChargee: (String?) -> Unit,
    modifier: Modifier
) {
    val scriptActuel by rememberUpdatedState(script)
    val rappel by rememberUpdatedState(onChampsRemplis)
    val pageChargee by rememberUpdatedState(onPageChargee)
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                // JavaScript nécessaire au pré-remplissage ; la page reste celle du site, rien n'est envoyé à sa place
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(vue: WebView, adresse: String?) {
                        // Page de confirmation du site : son numéro de dossier est gardé (correctif 07)
                        pageChargee(adresse)
                        vue.evaluateJavascript(scriptActuel) { resultat -> rappel(resultat?.toIntOrNull() ?: 0) }
                    }
                }
                loadUrl(url)
            }
        }
    )
}

@Composable
private fun Actions(
    peutEnvoyer: Boolean,
    envoiAutomatique: Boolean,
    envoiEnCours: Boolean,
    message: String,
    onEnvoiAutomatique: () -> Unit,
    onDeclarer: () -> Unit
) {
    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (message.isNotBlank()) {
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (!peutEnvoyer) {
                Text(
                    "Postule d'abord à cette offre (ou ta candidature n'est plus « à envoyer ») : le pré-remplissage reste utilisable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }
            if (envoiAutomatique) {
                Button(onClick = onEnvoiAutomatique, enabled = !envoiEnCours, modifier = Modifier.fillMaxWidth()) {
                    if (envoiEnCours) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Envoi automatique (site de démonstration)")
                    }
                }
            }
            OutlinedButton(onClick = onDeclarer, enabled = !envoiEnCours, modifier = Modifier.fillMaxWidth()) {
                Text("J'ai envoyé ma candidature")
            }
        }
    }
}
