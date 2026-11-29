package com.postuli.app.ui.splash.ui_elements

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.postuli.app.R
import com.postuli.app.ui.splash.state_holder.SplashViewModel
import com.postuli.app.ui.theme.PostuliBleu
import kotlinx.coroutines.delay

/** Durée d'affichage de l'écran de démarrage. */
private const val DUREE_SPLASH_MS = 1500L

/**
 * Écran de démarrage : logo, nom et slogan sur le bleu du logo (le même en thème clair et sombre).
 * Pendant ce temps, SplashViewModel lit la session ; ensuite l'écran prévient MainActivity,
 * qui ouvre l'onglet Offres (jeton enregistré) ou l'écran de connexion.
 */
@Composable
fun SplashScreen(
    onTermine: (estConnecte: Boolean) -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    // Toujours appeler la dernière version de onTermine, même si l'écran est recomposé pendant l'attente
    val terminer = rememberUpdatedState(onTermine)
    var delaiEcoule by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(DUREE_SPLASH_MS)
        delaiEcoule = true
    }
    // On part quand le logo a été vu ET que la session est lue (les deux, dans n'importe quel ordre)
    LaunchedEffect(delaiEcoule, state.estConnecte) {
        val estConnecte = state.estConnecte
        if (delaiEcoule && estConnecte != null) {
            terminer.value(estConnecte)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostuliBleu)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.postuli_logo),
            contentDescription = "Logo Postuli",
            modifier = Modifier.size(140.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Postuli",
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Un seul dossier, toutes tes candidatures.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
    }
}
