package com.postuli.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.postuli.app.ui.auth.ui_elements.ConnexionScreen
import com.postuli.app.ui.auth.ui_elements.InscriptionScreen
import com.postuli.app.ui.candidature_list.ui_elements.CandidatureListScreen
import com.postuli.app.ui.dossier.ui_elements.DossierScreen
import com.postuli.app.ui.offre_list.ui_elements.OffreListScreen
import com.postuli.app.ui.profil.ui_elements.ProfilScreen
import com.postuli.app.ui.splash.ui_elements.SplashScreen
import com.postuli.app.ui.theme.PostuliTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Unique activité de l'application : elle applique le thème et contient le NavHost (comme dans Crypto),
 * dans un Scaffold qui affiche la barre du bas sur les 4 écrans principaux.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Le contenu s'étend sous les barres système ; chaque écran gère lui-même l'espace de la barre d'état
        enableEdgeToEdge()
        setContent {
            PostuliTheme {
                val navController = rememberNavController()
                val entreeActuelle by navController.currentBackStackEntryAsState()
                val routeActuelle = entreeActuelle?.destination?.route

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (afficherBarreDuBas(routeActuelle)) {
                            PostuliBottomBar(
                                routeActuelle = routeActuelle,
                                onOngletClick = { route ->
                                    navController.navigate(route) {
                                        // Un seul exemplaire de chaque onglet dans la pile, retour arrière vers Offres
                                        popUpTo(Screen.OffreListScreen.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.SplashScreen.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(route = Screen.SplashScreen.route) {
                            SplashScreen(onTermine = { estConnecte ->
                                val destination = if (estConnecte) {
                                    Screen.OffreListScreen.route
                                } else {
                                    Screen.ConnexionScreen.route
                                }
                                navController.navigate(destination) {
                                    // Le retour arrière ne doit jamais revenir sur l'écran de démarrage
                                    popUpTo(Screen.SplashScreen.route) { inclusive = true }
                                }
                            })
                        }
                        composable(route = Screen.ConnexionScreen.route) {
                            ConnexionScreen(
                                onConnecte = {
                                    navController.navigate(Screen.OffreListScreen.route) {
                                        // Une fois connectée, le retour arrière ne revient pas à la connexion
                                        popUpTo(Screen.ConnexionScreen.route) { inclusive = true }
                                    }
                                },
                                onCreerCompte = {
                                    navController.navigate(Screen.InscriptionScreen.route) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        composable(route = Screen.InscriptionScreen.route) {
                            InscriptionScreen(
                                onInscrit = {
                                    navController.navigate(Screen.OffreListScreen.route) {
                                        // Retire Inscription ET Connexion (en dessous) de la pile
                                        popUpTo(Screen.ConnexionScreen.route) { inclusive = true }
                                    }
                                },
                                onRetourConnexion = { navController.popBackStack() }
                            )
                        }
                        composable(route = Screen.OffreListScreen.route) {
                            OffreListScreen()
                        }
                        composable(route = Screen.DossierScreen.route) {
                            DossierScreen()
                        }
                        composable(route = Screen.CandidatureListScreen.route) {
                            CandidatureListScreen()
                        }
                        composable(route = Screen.ProfilScreen.route) {
                            ProfilScreen(onDeconnecte = {
                                navController.navigate(Screen.ConnexionScreen.route) {
                                    // Vide toute la pile : après la déconnexion, aucun écran protégé n'est accessible
                                    popUpTo(navController.graph.id) { inclusive = true }
                                }
                            })
                        }
                    }
                }
            }
        }
    }
}
