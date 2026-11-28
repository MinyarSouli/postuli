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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.postuli.app.R
import com.postuli.app.ui.theme.PostuliBleu
import kotlinx.coroutines.delay

/** Durée d'affichage de l'écran de démarrage. */
private const val DUREE_SPLASH_MS = 1500L

/**
 * Écran de démarrage : logo, nom et slogan sur le bleu du logo (le même en thème clair et sombre).
 * Après un court instant, il prévient MainActivity, qui ouvre l'onglet Offres
 * (à partir de la phase 8 : l'écran de connexion si aucune session n'est enregistrée).
 */
@Composable
fun SplashScreen(onTermine: () -> Unit) {
    // Toujours appeler la dernière version de onTermine, même si l'écran est recomposé pendant l'attente
    val terminer = rememberUpdatedState(onTermine)
    LaunchedEffect(Unit) {
        delay(DUREE_SPLASH_MS)
        terminer.value()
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
